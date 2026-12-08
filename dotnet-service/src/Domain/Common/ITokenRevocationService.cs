namespace Domain.Common;

/// <summary>Token 吊销服务端口（由基础设施实现，供应用内层依赖此抽象）</summary>
public interface ITokenRevocationService
{
    /// <summary>吊销指定 TokenId，使其立即使失效</summary>
    void Revoke(string tokenId);
}
