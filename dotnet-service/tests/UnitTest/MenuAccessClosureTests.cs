using Domain.Identity.Aggregates.MenuAggregate;

namespace UnitTest;

/// <summary>
/// 菜单授权闭包（Menu.ResolveClosure）：勾子补父、勾目录展开后代、禁用与可达性、分支隔离。
/// </summary>
public class MenuAccessClosureTests
{
    private static Menu Node(string code, string? parent, Menu.MenuTypeEnum type, int sort = 0, bool status = true)
        => new()
        {
            Code = code,
            Name = code,
            ParentCode = parent,
            MenuType = type,
            Sort = sort,
            Status = status
        };

    private static readonly Menu SystemDir = Node("SYSTEM", "", Menu.MenuTypeEnum.DIRECTORY, 6);
    private static readonly Menu Speech = Node("LOG_LOGIN", "SYSTEM", Menu.MenuTypeEnum.MENU, 5);
    private static readonly Menu Topic = Node("SYS_NOTICE", "SYSTEM", Menu.MenuTypeEnum.MENU, 4);
    private static readonly Menu TopicButton = Node("SYS_NOTICE_DEL", "SYS_NOTICE", Menu.MenuTypeEnum.BUTTON, 1);
    private static readonly Menu File = Node("FILE", "", Menu.MenuTypeEnum.DIRECTORY, 9);
    private static readonly Menu Personal = Node("FILE_PERSONAL", "FILE", Menu.MenuTypeEnum.MENU, 2);

    private static List<Menu> All() => [SystemDir, Topic, TopicButton, Speech, File, Personal];

    [Fact]
    public void 勾子菜单_自动补父目录且不泄漏兄弟()
    {
        var result = Menu.ResolveClosure(All(), ["SYS_NOTICE"]);

        Assert.Equal(["SYSTEM", "SYS_NOTICE"], result.Select(m => m.Code).OrderBy(c => c, StringComparer.Ordinal));
        Assert.DoesNotContain(result, m => m.Code == "LOG_LOGIN");      // 父目录只补不展开
        Assert.DoesNotContain(result, m => m.Code == "SYS_NOTICE_DEL");   // 按钮不向下展开
    }

    [Fact]
    public void 勾目录_展开全部后代()
    {
        var result = Menu.ResolveClosure(All(), ["SYSTEM"]);

        Assert.Equal(["LOG_LOGIN", "SYSTEM", "SYS_NOTICE"], result.Select(m => m.Code).OrderBy(c => c, StringComparer.Ordinal));
    }

    [Fact]
    public void 勾目录_不会带出其他分支()
    {
        var result = Menu.ResolveClosure(All(), ["FILE"]);

        Assert.Equal(["FILE", "FILE_PERSONAL"], result.Select(m => m.Code).OrderBy(c => c, StringComparer.Ordinal));
        Assert.DoesNotContain(result, m => m.Code.StartsWith("SYSTEM"));
    }

    [Fact]
    public void 目录禁用_整棵子树不可达()
    {
        var disabledTopic = Node("SYS_NOTICE", "SYSTEM", Menu.MenuTypeEnum.MENU, 4, status: false);
        var enabledSystem = Node("SYSTEM", "", Menu.MenuTypeEnum.DIRECTORY, 6, status: true);
        // 仓储只返回启用菜单，这里模拟：目录启用、子菜单禁用
        var result = Menu.ResolveClosure([enabledSystem, disabledTopic], ["SYSTEM"]);

        Assert.Equal(["SYSTEM"], result.Select(m => m.Code));
    }

    [Fact]
    public void 父目录禁用_子菜单即使启用也不可达()
    {
        // 仓储不会返回禁用的父目录，子菜单成为孤儿
        var result = Menu.ResolveClosure([Topic, TopicButton], ["SYS_NOTICE"]);

        Assert.Empty(result);
    }

    [Fact]
    public void 已删除或未知编码_直接忽略()
    {
        var result = Menu.ResolveClosure(All(), ["NOT_EXISTS"]);

        Assert.Empty(result);
    }

    [Fact]
    public void 结果按Sort升序()
    {
        var result = Menu.ResolveClosure(All(), ["SYSTEM"]);

        Assert.Equal([4, 5, 6], result.Select(m => m.Sort).ToArray());   // TOPIC(4) < SPEECH(5) < SYSTEM(6)
    }
}
