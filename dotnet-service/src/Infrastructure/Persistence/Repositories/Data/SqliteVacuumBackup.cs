using System.Data;
using System.Data.Common;
using Domain.Common;
using Domain.Data;
using Microsoft.EntityFrameworkCore;

namespace Infrastructure.Persistence.Repositories.Data;

/// <summary>
/// SQLite 写前备份：整库 <c>VACUUM INTO</c> 到 <c>backups/</c>，滚动保留
/// <see cref="DataAdminConstants.MaxBackups"/> 份。
/// <para><c>VACUUM</c> 不能跑在事务里，调用方必须在开启事务前执行。</para>
/// </summary>
public class SqliteVacuumBackup : IDataBackupStrategy
{
    private readonly AppDbContext _dbContext;

    public SqliteVacuumBackup(AppDbContext dbContext) => _dbContext = dbContext;

    /// <inheritdoc />
    public async Task<string?> BackupAsync(IReadOnlyList<string> tables, CancellationToken cancellationToken = default)
    {
        if (!_dbContext.Database.IsSqlite())
            return null;

        var connection = _dbContext.Database.GetDbConnection();
        var dataSource = connection.DataSource;
        if (string.IsNullOrWhiteSpace(dataSource) || dataSource == ":memory:")
            return null;

        var databasePath = Path.GetFullPath(dataSource);
        var directory = Path.Combine(
            Path.GetDirectoryName(databasePath) ?? Directory.GetCurrentDirectory(),
            DataAdminConstants.BackupFolderName);
        Directory.CreateDirectory(directory);

        var fileName = $"{DataAdminConstants.BackupFilePrefix}{DateTime.Now:yyyyMMddHHmmssfff}.db";
        var filePath = Path.Combine(directory, fileName);

        try
        {
            var tempConnection = await OpenAsync(connection, cancellationToken);

            await using var command = tempConnection.CreateCommand();
            command.CommandText = "VACUUM INTO @path";
            command.CommandTimeout = DataAdminConstants.CommandTimeoutSeconds * 2;

            var parameter = command.CreateParameter();
            parameter.ParameterName = "@path";
            parameter.Value = filePath;
            command.Parameters.Add(parameter);

            await command.ExecuteNonQueryAsync(cancellationToken);
        }
        catch (Exception ex) when (ex is not BusinessException)
        {
            throw new BusinessException(500, "写操作前自动备份失败，已取消执行：" + ex.Message);
        }

        Cleanup(directory);
        return fileName;
    }

    private static async Task<DbConnection> OpenAsync(DbConnection connection, CancellationToken cancellationToken)
    {
        if (connection.State != ConnectionState.Open)
            await connection.OpenAsync(cancellationToken);

        return connection;
    }

    private static void Cleanup(string directory)
    {
        try
        {
            var expired = Directory
                .GetFiles(directory, DataAdminConstants.BackupFilePrefix + "*.db")
                .OrderByDescending(File.GetLastWriteTimeUtc)
                .Skip(DataAdminConstants.MaxBackups)
                .ToList();

            foreach (var file in expired)
                File.Delete(file);
        }
        catch
        {
            // 清理失败不影响主流程
        }
    }
}
