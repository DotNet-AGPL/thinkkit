using Application.Ai.Services;

namespace UnitTest;

/// <summary>会话标识：按用户稳定派生（网关据此做路由与缓存），并能在异步流内正确恢复</summary>
public class AiSessionContextTests
{
    [Fact]
    public void Create_IsStablePerUser()
    {
        var first = AiSessionContext.Create("ADMIN001");
        var second = AiSessionContext.Create("ADMIN001");

        Assert.Equal(first, second);
        Assert.StartsWith("ses_", first);
        Assert.Equal("ses_".Length + 24, first.Length);
        Assert.NotEqual(first, AiSessionContext.Create("ADMIN002"));
    }

    [Fact]
    public void Begin_SetsAndRestoresCurrent()
    {
        var before = AiSessionContext.Current;

        using (AiSessionContext.Begin("UNIT-TEST-USER"))
        {
            Assert.Equal(AiSessionContext.Create("UNIT-TEST-USER"), AiSessionContext.Current);
        }

        Assert.Equal(before, AiSessionContext.Current);
    }
}
