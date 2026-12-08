using System.Reflection;
using Domain.Common;
using Domain.Identity.Aggregates.MenuAggregate;
using PolyType;

namespace UnitTest;

/// <summary>
/// 形状覆盖守卫：保证"应注解的类型"都实现了 <see cref="IShapeable{T}"/>（即 [GenerateShape]）。
/// 一旦新增实体 / Vo / Dto 忘了注解，本测试立刻红 —— 防止 PolyType 储备出现"静默缺口"。
///
/// 说明：本测试用反射当"权威"（测试非运行时热路径）。
/// 范围：Domain 实体 + Application 的 Vo/Dto（含内嵌类）。
/// WebApi 的 Models 未被测试项目引用，暂不在此守卫（由 skill 生成校验/扫描脚本覆盖）。
/// 注：开放泛型（IsGenericTypeDefinition）不在此守卫——它们本就需要 witness 才能有形状。
/// </summary>
public class PolyTypeShapeCoverageGuardTests
{
    private static readonly Type ShapeableOpenGeneric = typeof(IShapeable<>);

    private static bool HasShape(Type t) => ShapeableOpenGeneric.MakeGenericType(t).IsAssignableFrom(t);

    private static Type[] SafeTypes(Assembly assembly)
    {
        try { return assembly.GetTypes(); }
        catch (ReflectionTypeLoadException e)
        {
            return e.Types.Where(t => t is not null).Cast<Type>().ToArray();
        }
    }

    /// <summary>候选：public/internal 可见的、非抽象、非开放泛型、非私有嵌套 的类。</summary>
    private static IEnumerable<Type> ConcreteClasses(Assembly assembly) =>
        SafeTypes(assembly).Where(t =>
            t.IsClass &&
            !t.IsAbstract &&
            !t.IsGenericTypeDefinition &&
            !t.IsNestedPrivate &&
            (t.IsPublic || t.IsNestedPublic || t.IsNestedFamily || t.IsNestedFamORAssem));

    private static string Name(Type t) => t.FullName ?? t.Name;

    [Fact]
    public void Domain_Entities_All_Have_Shape()
    {
        var targets = ConcreteClasses(typeof(Menu).Assembly)
            .Where(t => typeof(IBaseEntity).IsAssignableFrom(t))
            .ToList();

        Assert.NotEmpty(targets); // 防空跑（避免"0 个目标也通过"）
        var missing = targets.Where(t => !HasShape(t)).Select(Name).ToList();
        Assert.True(missing.Count == 0, $"Domain 实体缺少 [GenerateShape]（应 partial + [GenerateShape]）：\n  {string.Join("\n  ", missing)}");
    }

    [Fact]
    public void Application_Vo_Dto_All_Have_Shape()
    {
        var targets = ConcreteClasses(typeof(Application.Identity.Menus.Vo.MenuManageVo).Assembly)
            .Where(t => t.Namespace is { } ns && (ns.EndsWith(".Vo") || ns.EndsWith(".Dto")))
            .ToList();

        Assert.NotEmpty(targets);
        var missing = targets.Where(t => !HasShape(t)).Select(Name).ToList();
        Assert.True(missing.Count == 0, $"Application Vo/Dto 缺少 [GenerateShape]（应 partial + [GenerateShape]）：\n  {string.Join("\n  ", missing)}");
    }
}
