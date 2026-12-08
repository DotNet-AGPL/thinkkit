using Domain.Common;

namespace Infrastructure.Persistence;

/// <summary>工作单元实现（仅通过 IUnitOfWork 注入）</summary>
[Scoped]
internal class UnitOfWork : IUnitOfWork, IDisposable
{
    private readonly AppDbContext _dbContext;

    public UnitOfWork(AppDbContext dbContext)
    {
        _dbContext = dbContext;
    }

    public Task<int> CommitAsync()
    {
        return _dbContext.SaveChangesAsync();
    }

    public int Commit()
    {
        return _dbContext.SaveChanges();
    }

    public void Dispose()
    {
        _dbContext?.Dispose();
    }
}
