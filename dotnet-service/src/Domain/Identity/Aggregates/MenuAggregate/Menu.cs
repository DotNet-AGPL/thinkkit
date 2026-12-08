using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using System.Text.Json.Serialization;
using Domain.Common;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Domain.Identity.Aggregates.MenuAggregate;

/// <summary>菜单实体 - 聚合根</summary>
[Description("菜单实体 - 聚合根")]
[GenerateShape]
public partial class Menu : BaseEntity, ICopyable<Menu>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(Menu))]
    public Menu() { }

    /// <summary>版本化：生成同型副本（关旧开新用；非反射，AOT 安全）</summary>
    public Menu Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial Menu Copy(Menu source);
    }

    /// <summary>解析菜单类型（大小写不敏感；无法解析返回 null=未指定）</summary>
    public static MenuTypeEnum? ParseMenuType(string? value) => value.ParseOrNull<MenuTypeEnum>();

    /// <summary>菜单名称</summary>
    [Description("菜单名称")]
    public string Name { get; set; } = string.Empty;

    /// <summary>菜单描述</summary>
    [Description("菜单描述")]
    public string? Description { get; set; }

    /// <summary>父级编码</summary>
    [Description("父级编码")]
    public string? ParentCode { get; set; }

    /// <summary>祖级路径</summary>
    [Description("祖级路径")]
    public string? Ancestors { get; set; }

    /// <summary>菜单类型</summary>
    [JsonConverter(typeof(JsonStringEnumConverter))]
    [Description("菜单类型")]
    public MenuTypeEnum MenuType { get; set; } = MenuTypeEnum.DIRECTORY;

    /// <summary>排序</summary>
    [Description("排序")]
    public int Sort { get; set; }

    /// <summary>路由路径</summary>
    [Description("路由路径")]
    public string? Path { get; set; }

    /// <summary>状态</summary>
    [Description("状态")]
    public bool Status { get; set; } = true;

    /// <summary>图标</summary>
    [Description("图标")]
    public string? Icon { get; set; }

    /// <summary>权限标识</summary>
    [Description("权限标识")]
    public string? Permission { get; set; }

    /// <summary>不变量：仅"菜单"类型（MENU）可作为首页菜单</summary>
    public void EnsureHomeEligible()
    {
        if (MenuType != MenuTypeEnum.MENU)
            throw new BusinessException(400, "首页菜单必须是菜单类型");
    }

    /// <summary>
    /// 菜单授权闭包：把「角色显式勾选的菜单」展开为一个自洽的菜单集合。
    /// <para>
    /// 迭代实现（队列，非递归），方向不对称：
    /// <list type="bullet">
    /// <item>向下：只有显式勾选的目录才展开全部后代（勾目录 = 整块授权）；</item>
    /// <item>向上：为显式授权节点补齐父目录，仅用于把树挂起来，<b>不会</b>再触发向下展开，
    /// 否则「勾一个子菜单」会经由父目录把同目录兄弟全部授权出去。</item>
    /// </list>
    /// 只接受「启用且未删除」的菜单；父目录被禁用时整个子树不可达，会被剔除。
    /// </para>
    /// </summary>
    /// <param name="enabledMenus">全部启用菜单（Status=true 且未删除）</param>
    /// <param name="grantedMenuCodes">角色直接勾选的菜单编码</param>
    /// <returns>按 Sort、Code 排序的闭包结果</returns>
    public static List<Menu> ResolveClosure(
        IReadOnlyList<Menu> enabledMenus,
        IEnumerable<string> grantedMenuCodes)
    {
        var byCode = new Dictionary<string, Menu>(StringComparer.Ordinal);
        var childrenByParent = new Dictionary<string, List<string>>(StringComparer.Ordinal);
        foreach (var menu in enabledMenus)
        {
            // 防御性过滤：调用方即使传入未过滤的数据，也不会授权已禁用/已删除的菜单
            if (!menu.Status || menu.Deleted)
                continue;

            byCode[menu.Code] = menu;
            if (string.IsNullOrEmpty(menu.ParentCode))
                continue;

            if (!childrenByParent.TryGetValue(menu.ParentCode, out var children))
            {
                children = new List<string>();
                childrenByParent[menu.ParentCode] = children;
            }

            children.Add(menu.Code);
        }

        // 1) 向下闭包：只从「显式勾选」的节点出发，目录节点展开全部后代
        var expanded = new Dictionary<string, Menu>(StringComparer.Ordinal);
        var queue = new Queue<string>(grantedMenuCodes.Distinct(StringComparer.Ordinal));

        while (queue.Count > 0)
        {
            var code = queue.Dequeue();
            if (!byCode.TryGetValue(code, out var menu))
                continue;   // 已删除 / 已禁用 → 不授权、不显示

            if (!expanded.TryAdd(code, menu))
                continue;   // 已处理

            // 目录 → 全部直接子节点（子节点入队后继续展开孙节点）
            if (menu.MenuType == MenuTypeEnum.DIRECTORY
                && childrenByParent.TryGetValue(code, out var children))
            {
                foreach (var child in children)
                    queue.Enqueue(child);
            }
        }

        // 2) 向上补父目录：仅用于把树挂起来，不再向下展开
        var closed = new Dictionary<string, Menu>(expanded, StringComparer.Ordinal);
        var upward = new Queue<string>(expanded.Values
            .Select(menu => menu.ParentCode)
            .Where(code => !string.IsNullOrEmpty(code))
            .Select(code => code!)
            .Distinct(StringComparer.Ordinal));

        while (upward.Count > 0)
        {
            var code = upward.Dequeue();
            if (!byCode.TryGetValue(code, out var parent))
                continue;

            if (!closed.TryAdd(code, parent))
                continue;

            if (!string.IsNullOrEmpty(parent.ParentCode))
                upward.Enqueue(parent.ParentCode);
        }

        // 3) 根可达性过滤：父目录禁用时，其子孙即使自身启用也不可达，必须剔除
        var reachable = new HashSet<string>(StringComparer.Ordinal);
        var walk = new Queue<string>(closed.Values
            .Where(menu => string.IsNullOrEmpty(menu.ParentCode))
            .Select(menu => menu.Code));

        while (walk.Count > 0)
        {
            var parent = walk.Dequeue();
            if (!reachable.Add(parent))
                continue;

            if (!childrenByParent.TryGetValue(parent, out var children))
                continue;

            foreach (var child in children.Where(closed.ContainsKey))
                walk.Enqueue(child);
        }

        return closed.Values
            .Where(menu => reachable.Contains(menu.Code))
            .OrderBy(menu => menu.Sort)
            .ThenBy(menu => menu.Code, StringComparer.Ordinal)
            .ToList();
    }

    /// <summary>菜单类型枚举</summary>
    public enum MenuTypeEnum
    {
        DIRECTORY,
        MENU,
        BUTTON
    }
}
