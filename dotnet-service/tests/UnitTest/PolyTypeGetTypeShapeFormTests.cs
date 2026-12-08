using Domain.Identity.Aggregates.MenuAggregate;
using PolyType;
using PolyType.Abstractions;

namespace UnitTest;

/// <summary>
/// 固化"如何取到源生成形状"的**正确调用形式**：
/// - 加了 [GenerateShape] 的实体（如 Menu）具备 IShapeable&lt;Menu&gt;，可解析出 <see cref="ITypeShape{T}"/>；
/// - 但 <c>GetTypeShape</c> 是**显式实现的 static abstract 接口成员**，**不能** <c>Menu.GetTypeShape()</c> 直接从类名调用；
///   必须经 <see cref="TypeShapeResolver.Resolve{T}()"/> 或泛型约束下的 <c>T.GetTypeShape()</c>。
/// </summary>
public class PolyTypeGetTypeShapeFormTests
{
    /// <summary>① 编译期已知类型：官方推荐入口。</summary>
    [Fact]
    public void Resolve_T_Works_For_Entity()
    {
        ITypeShape<Menu> shape = TypeShapeResolver.Resolve<Menu>();

        Assert.NotNull(shape);
        Assert.Equal(typeof(Menu), shape.Type);
    }

    /// <summary>② 泛型约束下可直接调 static abstract：<c>T.GetTypeShape()</c>。</summary>
    private static ITypeShape<T> ViaStaticAbstract<T>() where T : IShapeable<T>
        => T.GetTypeShape();

    [Fact]
    public void Generic_StaticAbstract_Works_For_Entity()
    {
        var shape = ViaStaticAbstract<Menu>();

        Assert.Equal(typeof(Menu), shape.Type);
        Assert.Contains(
            Assert.IsAssignableFrom<IObjectTypeShape<Menu>>(shape).Properties,
            p => p.Name == "Name");
    }

    /// <summary>③ 事实固化：Menu 实现了 IShapeable&lt;Menu&gt;（形状正是经该接口取得的）。</summary>
    [Fact]
    public void Entity_Implements_IShapeable()
    {
        Assert.True(typeof(IShapeable<Menu>).IsAssignableFrom(typeof(Menu)));
    }

    // ❌ 以下写法**无法编译**，故只能以注释形式固化认知（不要照抄进代码）：
    //    ITypeShape<Menu> a = Menu.GetTypeShape();              // 显式静态接口实现：从类名不可见
    //    ITypeShape<Menu> b = IShapeable<Menu>.GetTypeShape();  // static abstract 成员不能在接口类型上直接调用
}
