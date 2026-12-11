using Microsoft.AspNetCore.Http;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.ChangeTracking;
using Microsoft.EntityFrameworkCore.Diagnostics;
using Microsoft.Extensions.Caching.Memory;
using Microsoft.Extensions.Logging;
using Domain.Audit.Aggregates.OperationConfigAggregate;
using Domain.Audit.Aggregates.OperationLogAggregate;
using Domain.Permission.Aggregates.EntityMetaAggregate;
using Domain.Common;

namespace Infrastructure.Persistence.Interceptors;

/// <summary>
/// 操作日志 EF Core 拦截器（INSERT/UPDATE/DELETE + 字段级明细）
/// 仅记录命中 OperationConfig 且启用拦截的表；软删除（UPDATE deleted=1）记为 DELETE。
/// </summary>
[Scoped(typeof(SaveChangesOperationLogInterceptor))]
public class SaveChangesOperationLogInterceptor : SaveChangesInterceptor
{
    private const int ChangeAdd = 1;
    private const int ChangeModify = 2;
    private const int ChangeDelete = 3;

    private static readonly HashSet<string> SkipTables = new(StringComparer.OrdinalIgnoreCase)
    {
        "sys_operation_log", "sys_operation_log_detail", "sys_data_query_log"
    };

    private const string InterceptConfigCacheKey = "oplog:intercept-configs";
    private static readonly TimeSpan ConfigCacheTtl = TimeSpan.FromSeconds(60);

    private readonly IHttpContextAccessor _httpContextAccessor;
    private readonly ILogger<SaveChangesOperationLogInterceptor> _logger;
    private readonly IMemoryCache _cache;
    private readonly List<(OperationLog Log, List<OperationLogDetail> Details)> _pending = new();
    private bool _persisting;

    public SaveChangesOperationLogInterceptor(
        IHttpContextAccessor httpContextAccessor,
        ILogger<SaveChangesOperationLogInterceptor> logger,
        IMemoryCache cache)
    {
        _httpContextAccessor = httpContextAccessor;
        _logger = logger;
        _cache = cache;
    }

    /// <summary>拦截配置缓存项（仅启用拦截的表，避免跨上下文复用被跟踪实体）</summary>
    private sealed record OperationLogInterceptConfig(string TableName, string? TableComment, string? InterceptOperations, string? BizKeyColumn);

    /// <summary>实体字段元数据缓存项</summary>
    private sealed record EntityMetaItem(string? ColumnName, string? FieldName, string? FieldType);

    private static string MetaCacheKey(string tableName) => $"oplog:meta:{tableName}";

    public override InterceptionResult<int> SavingChanges(DbContextEventData eventData, InterceptionResult<int> result)
    {
        Collect(eventData.Context);
        return base.SavingChanges(eventData, result);
    }

    public override async ValueTask<InterceptionResult<int>> SavingChangesAsync(DbContextEventData eventData, InterceptionResult<int> result, CancellationToken cancellationToken = default)
    {
        Collect(eventData.Context);
        return await base.SavingChangesAsync(eventData, result, cancellationToken);
    }

    public override int SavedChanges(SaveChangesCompletedEventData eventData, int result)
    {
        PersistDetails(eventData.Context);
        return base.SavedChanges(eventData, result);
    }

    public override async ValueTask<int> SavedChangesAsync(SaveChangesCompletedEventData eventData, int result, CancellationToken cancellationToken = default)
    {
        await PersistDetailsAsync(eventData.Context, cancellationToken);
        return await base.SavedChangesAsync(eventData, result, cancellationToken);
    }

    private void Collect(DbContext? context)
    {
        if (_persisting || context == null)
            return;

        var httpContext = _httpContextAccessor.HttpContext;
        if (httpContext == null)
            return;

        var entries = context.ChangeTracker.Entries()
            .Where(e => e.State is EntityState.Added or EntityState.Modified or EntityState.Deleted)
            .Where(e => !SkipTables.Contains(e.Metadata.GetTableName() ?? string.Empty))
            .ToList();
        if (entries.Count == 0)
            return;

        var configs = _cache.GetOrCreate(InterceptConfigCacheKey, cacheEntry =>
        {
            cacheEntry.AbsoluteExpirationRelativeToNow = ConfigCacheTtl;
            return context.Set<OperationConfig>().Current()
                .IgnoreQueryFilters()
                .AsNoTracking()
                .Where(c => c.InterceptEnabled)
                .Select(c => new OperationLogInterceptConfig(c.TableName, c.TableComment, c.InterceptOperations, c.BizKeyColumn))
                .ToList();
        }) ?? new List<OperationLogInterceptConfig>();
        if (configs.Count == 0)
            return;

        var configByTable = configs
            .GroupBy(c => c.TableName)
            .ToDictionary(g => g.Key, g => g.First(), StringComparer.OrdinalIgnoreCase);

        var operatorCode = httpContext.User.FindFirst("userCode")?.Value;
        var operatorName = httpContext.User.FindFirst("username")?.Value;

        foreach (var entry in entries)
        {
            try
            {
                var tableName = entry.Metadata.GetTableName();
                if (string.IsNullOrEmpty(tableName) || !configByTable.TryGetValue(tableName, out var config))
                    continue;

                var opType = ResolveOperationType(entry);
                if (!ShouldIntercept(config, opType))
                    continue;

                var details = BuildDetails(context, entry, tableName, opType);

                // UPDATE 无实际字段变化时不记录（仅记录真实变更）
                if (opType == "UPDATE" && details.Count == 0)
                    continue;

                var log = new OperationLog
                {
                    Code = new OperationLog().GenerateCode(),
                    OperationType = opType,
                    OperationDesc = BuildOperationDesc(opType, config),
                    TargetTable = tableName,
                    TargetRecordId = GetPrimaryKeyValue(entry),
                    TargetRecordName = GetBizKeyValue(entry, config.BizKeyColumn),
                    ConfigTableName = config.TableName,
                    SqlType = opType,
                    RequestMethod = httpContext.Request.Method,
                    RequestUrl = httpContext.Request.Path,
                    IpAddress = httpContext.Connection.RemoteIpAddress?.ToString(),
                    UserAgent = httpContext.Request.Headers.UserAgent.ToString(),
                    OperatorCode = operatorCode,
                    OperatorName = operatorName,
                    ChangeCount = details.Count,
                    ResponseCode = 200
                };

                context.Set<OperationLog>().Add(log);
                _pending.Add((log, details));
            }
            catch (Exception ex)
            {
                _logger.LogError(ex, "生成操作日志失败: {Table}", entry.Metadata.GetTableName());
            }
        }
    }

    private void PersistDetails(DbContext? context)
    {
        if (context == null || _pending.Count == 0)
            return;

        var batch = _pending.ToList();
        _pending.Clear();
        _persisting = true;
        try
        {
            foreach (var (log, details) in batch)
            {
                foreach (var detail in details)
                {
                    detail.OperationLogId = log.Id;
                    context.Set<OperationLogDetail>().Add(detail);
                }
            }
            context.SaveChanges();
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "写入操作日志明细失败");
        }
        finally
        {
            _persisting = false;
        }
    }

    private async Task PersistDetailsAsync(DbContext? context, CancellationToken cancellationToken)
    {
        if (context == null || _pending.Count == 0)
            return;

        var batch = _pending.ToList();
        _pending.Clear();
        _persisting = true;
        try
        {
            foreach (var (log, details) in batch)
            {
                foreach (var detail in details)
                {
                    detail.OperationLogId = log.Id;
                    context.Set<OperationLogDetail>().Add(detail);
                }
            }
            await context.SaveChangesAsync(cancellationToken);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "写入操作日志明细失败");
        }
        finally
        {
            _persisting = false;
        }
    }

    private static string ResolveOperationType(EntityEntry entry)
    {
        if (entry.State == EntityState.Added)
            return "INSERT";
        if (entry.State == EntityState.Deleted)
            return "DELETE";

        // Modified：deleted 由 false 变 true 视为软删除 → DELETE
        var deletedProp = entry.Properties.FirstOrDefault(p => p.Metadata.Name == "Deleted");
        if (deletedProp != null && deletedProp.IsModified &&
            deletedProp.CurrentValue is bool cur && cur &&
            deletedProp.OriginalValue is bool org && !org)
        {
            return "DELETE";
        }

        return "UPDATE";
    }

    private static bool ShouldIntercept(OperationLogInterceptConfig config, string operationType)
    {
        if (string.IsNullOrWhiteSpace(config.InterceptOperations))
            return false;
        return config.InterceptOperations.Contains(operationType, StringComparison.OrdinalIgnoreCase);
    }

    private static string BuildOperationDesc(string operationType, OperationLogInterceptConfig config)
    {
        var label = operationType switch
        {
            "INSERT" => "创建",
            "UPDATE" => "更新",
            "DELETE" => "删除",
            _ => operationType
        };
        var name = string.IsNullOrWhiteSpace(config.TableComment) ? config.TableName : config.TableComment;
        return $"{label} {name}";
    }

    private static string? GetPrimaryKeyValue(EntityEntry entry)
    {
        var pk = entry.Properties.FirstOrDefault(p => p.Metadata.IsPrimaryKey());
        if (pk == null)
            return null;
        var value = entry.State == EntityState.Deleted ? pk.OriginalValue : pk.CurrentValue;
        return value?.ToString();
    }

    private static string? GetBizKeyValue(EntityEntry entry, string? bizKeyColumn)
    {
        if (string.IsNullOrWhiteSpace(bizKeyColumn))
            return null;

        var prop = entry.Properties.FirstOrDefault(p =>
            string.Equals(p.Metadata.GetColumnName(), bizKeyColumn, StringComparison.OrdinalIgnoreCase));
        if (prop == null)
            return null;

        var value = entry.State == EntityState.Deleted ? prop.OriginalValue : prop.CurrentValue;
        return value?.ToString();
    }

    private List<OperationLogDetail> BuildDetails(DbContext context, EntityEntry entry, string tableName, string opType)
    {
        var pkValue = GetPrimaryKeyValue(entry);
        var changeType = opType switch
        {
            "INSERT" => ChangeAdd,
            "DELETE" => ChangeDelete,
            _ => ChangeModify
        };

        // 字段显示名（EntityMeta，按表缓存）
        var metaByColumn = _cache.GetOrCreate(MetaCacheKey(tableName), cacheEntry =>
        {
            cacheEntry.AbsoluteExpirationRelativeToNow = ConfigCacheTtl;
            return context.Set<EntityMeta>().Current()
                .IgnoreQueryFilters()
                .AsNoTracking()
                .Where(m => m.TableName == tableName)
                .Select(m => new EntityMetaItem(m.ColumnName, m.FieldName, m.FieldType))
                .ToList()
                .GroupBy(m => m.ColumnName ?? string.Empty, StringComparer.OrdinalIgnoreCase)
                .ToDictionary(g => g.Key, g => g.First(), StringComparer.OrdinalIgnoreCase);
        }) ?? new Dictionary<string, EntityMetaItem>(StringComparer.OrdinalIgnoreCase);

        var details = new List<OperationLogDetail>();

        var props = opType == "UPDATE"
            ? entry.Properties.Where(p => p.IsModified && !Equals(p.OriginalValue, p.CurrentValue)).ToList()
            : entry.Properties.ToList();

        foreach (var prop in props)
        {
            var columnName = prop.Metadata.GetColumnName();
            if (string.IsNullOrEmpty(columnName))
                continue;

            var oldValue = opType == "INSERT" ? null : FormatValue(prop.OriginalValue);
            var newValue = opType == "DELETE" ? null : FormatValue(prop.CurrentValue);

            metaByColumn.TryGetValue(columnName, out var meta);
            var displayName = !string.IsNullOrWhiteSpace(meta?.FieldName) ? meta!.FieldName! : columnName;

            details.Add(new OperationLogDetail
            {
                Code = new OperationLogDetail().GenerateCode(),
                TableName = tableName,
                RecordId = pkValue,
                FieldName = columnName,
                ColumnName = columnName,
                FieldDesc = meta?.FieldType,
                DisplayName = displayName,
                OldValue = oldValue,
                NewValue = newValue,
                OldValueDisplay = oldValue,
                NewValueDisplay = newValue,
                ChangeType = changeType
            });
        }

        return details;
    }

    private static string? FormatValue(object? value)
    {
        if (value == null)
            return null;
        return value switch
        {
            DateTime dt => dt.ToString("yyyy-MM-dd HH:mm:ss"),
            DateOnly d => d.ToString("yyyy-MM-dd"),
            bool b => b ? "true" : "false",
            _ => value.ToString()
        };
    }
}
