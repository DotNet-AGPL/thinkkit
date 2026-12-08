namespace Domain.Common;

/// <summary>分页结果</summary>
public class PageResult<T>
{
    /// <summary>数据列表</summary>
    public List<T> Records { get; set; } = new();

    /// <summary>总记录数</summary>
    public long Total { get; set; }

    /// <summary>每页大小</summary>
    public int Size { get; set; }

    /// <summary>当前页码</summary>
    public int Current { get; set; }

    /// <summary>总页数</summary>
    public int Pages => Size > 0 ? (int)Math.Ceiling(Total / (double)Size) : 0;
}
