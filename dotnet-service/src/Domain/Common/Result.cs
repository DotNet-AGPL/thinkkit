namespace Domain.Common;

/// <summary>带响应码的结果</summary>
public interface IResultCode
{
    /// <summary>响应码</summary>
    int Code { get; }
}

/// <summary>统一响应封装</summary>
public class Result : IResultCode
{
    /// <summary>响应码</summary>
    public int Code { get; set; }

    /// <summary>响应消息</summary>
    public string Message { get; set; } = string.Empty;

    /// <summary>响应数据</summary>
    public object? Data { get; set; }

    public static Result Success(object? data = null, string message = "success")
    {
        return new Result { Code = 200, Message = message, Data = data };
    }

    public static Result Error(string message, int code = 500)
    {
        return new Result { Code = code, Message = message, Data = null };
    }

    public static Result Error(int code, string message)
    {
        return new Result { Code = code, Message = message, Data = null };
    }
}

/// <summary>泛型统一响应封装</summary>
public class Result<T> : IResultCode
{
    /// <summary>响应码</summary>
    public int Code { get; set; }

    /// <summary>响应消息</summary>
    public string Message { get; set; } = string.Empty;

    /// <summary>响应数据</summary>
    public T? Data { get; set; }

    public static Result<T> Success(T data, string message = "success")
    {
        return new Result<T> { Code = 200, Message = message, Data = data };
    }

    public static Result<T> Error(string message, int code = 500)
    {
        return new Result<T> { Code = code, Message = message, Data = default };
    }

    public static Result<T> Error(int code, string message)
    {
        return new Result<T> { Code = code, Message = message, Data = default };
    }
}
