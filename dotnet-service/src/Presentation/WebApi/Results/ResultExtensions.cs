using Domain.Common;
using Microsoft.AspNetCore.Http;

namespace Presentation.Results;

/// <summary>统一响应转换（P2 接入 ApiJson 后改为使用 JsonTypeInfo）</summary>
public static class ResultExtensions
{
    /// <summary>将非泛型统一响应转换为 Minimal API 结果</summary>
    public static IResult ToApiResult(this Result result)
        => global::Microsoft.AspNetCore.Http.Results.Json(result, statusCode: result.Code);

    /// <summary>将泛型统一响应转换为 Minimal API 结果</summary>
    public static IResult ToApiResult<T>(this Result<T> result)
        => global::Microsoft.AspNetCore.Http.Results.Json(result, statusCode: result.Code);
}
