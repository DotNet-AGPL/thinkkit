using Microsoft.EntityFrameworkCore;
using Application.Storage.Files.Vo;
using Domain.Common;
using Domain.Storage.Aggregates.SysFileAggregate;

using Microsoft.AspNetCore.Http;
namespace Application.Storage.Files.Services;

/// <summary>文件服务</summary>
[Scoped]
public class SysFileAppService
{
    private readonly ISysFileRepository _sysFileRepository;
    private readonly IUnitOfWork _unitOfWork;
    private readonly string _basePath;

    public SysFileAppService(ISysFileRepository sysFileRepository, IUnitOfWork unitOfWork, IStoragePathProvider storagePathProvider)
    {
        _sysFileRepository = sysFileRepository;
        _unitOfWork = unitOfWork;
        _basePath = storagePathProvider.BasePath;
    }

    /// <summary>分页查询文件</summary>
    public async Task<PageResult<SysFileVo>> GetPagedAsync(int page, int size, string? fileName, string? fileType, DateTime? startDate, DateTime? endDate)
    {
        size = Math.Min(size, 500);
        var query = _sysFileRepository.GetQueryable().Current().Where(f => !f.Deleted);

        if (!string.IsNullOrEmpty(fileName))
            query = query.Where(f => f.FileName.Contains(fileName) || f.OriginalFileName.Contains(fileName));
        if (!string.IsNullOrEmpty(fileType))
            query = query.Where(f => f.FileExtension == fileType);
        if (startDate.HasValue)
            query = query.Where(f => f.CreateTime >= startDate.Value);
        if (endDate.HasValue)
            query = query.Where(f => f.CreateTime <= endDate.Value);

        var total = await query.CountAsync();
        var records = await query
            .OrderByDescending(f => f.CreateTime)
            .Skip((page - 1) * size)
            .Take(size)
            .ToListAsync();

        return new PageResult<SysFileVo>
        {
            Records = records.Select(SysFileVo.From).ToList(),
            Total = total,
            Size = size,
            Current = page
        };
    }

    /// <summary>按编码获取文件详情</summary>
    public async Task<SysFileVo?> GetDetailByCodeAsync(string code)
    {
        var file = await _sysFileRepository.GetByCodeAsync(code);
        return file == null ? null : SysFileVo.From(file);
    }

    /// <summary>按编码预览文件（返回下载地址）</summary>
    public async Task<string?> GetPreviewUrlByCodeAsync(string code)
    {
        var file = await _sysFileRepository.GetByCodeAsync(code);
        return file == null ? string.Empty : $"/sysFile/download/{file.Code}";
    }

    /// <summary>按编码获取文件实体</summary>
    public async Task<SysFile?> GetByCodeAsync(string code)
    {
        return await _sysFileRepository.GetByCodeAsync(code);
    }

    /// <summary>上传文件</summary>
    public async Task<SysFileVo> UploadAsync(Stream fileStream, string fileName, string? contentType)
    {
        var size = fileStream.CanSeek ? fileStream.Length : -1;
        if (size == 0)
        {
            throw new BusinessException(StatusCodes.Status400BadRequest, "上传文件不能为空");
        }

        var fileExtension = Path.GetExtension(fileName).ToLowerInvariant();
        var newFileName = $"{Guid.NewGuid():N}{fileExtension}";
        var relativePath = $"{DateTime.Now:yyyy-MM-dd}/{newFileName}";
        var filePath = Path.Combine(_basePath, relativePath);

        var directory = Path.GetDirectoryName(filePath);
        if (!string.IsNullOrEmpty(directory) && !Directory.Exists(directory))
        {
            Directory.CreateDirectory(directory);
        }

        await using (var stream = new FileStream(filePath, FileMode.CreateNew, FileAccess.Write, FileShare.None, 128 * 1024, FileOptions.SequentialScan))
        {
            await fileStream.CopyToAsync(stream, 128 * 1024);
        }

        var sysFile = new SysFile
        {
            FileName = newFileName,
            OriginalFileName = fileName,
            FilePath = relativePath,
            FileSize = fileStream.Position,
            FileType = contentType,
            FileExtension = fileExtension
        };

        _sysFileRepository.Add(sysFile);
        await _unitOfWork.CommitAsync();
        return SysFileVo.From(sysFile);
    }

    /// <summary>将存储相对路径解析为物理绝对路径（基于配置的存储根目录）</summary>
    public string ResolvePhysicalPath(string? relativePath)
    {
        if (string.IsNullOrEmpty(relativePath))
        {
            return string.Empty;
        }

        return Path.Combine(_basePath, relativePath);
    }

    /// <summary>删除文件</summary>
    public async Task DeleteAsync(string code)
    {
        var file = await _sysFileRepository.GetByCodeAsync(code);
        if (file == null)
        {
            return;
        }

        _sysFileRepository.Delete(file);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>批量删除文件</summary>
    public async Task BatchDeleteAsync(List<string> codes)
    {
        foreach (var code in codes)
        {
            var file = await _sysFileRepository.GetByCodeAsync(code);
            if (file != null)
            {
                _sysFileRepository.Delete(file);
            }
        }
        await _unitOfWork.CommitAsync();
    }
}
