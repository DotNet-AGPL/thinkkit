using System.ComponentModel;
using PolyType;
using PolyType.Abstractions;

namespace UnitTest;

/// <summary>POC 示例：用 [GenerateShape] 生成类型形状（反射无关）</summary>
[GenerateShape]
public partial class PolySampleDto
{
    [Description("名称")]
    public string Name { get; set; } = string.Empty;

    [Description("年龄")]
    public int Age { get; set; }
}

/// <summary>泛型类型（本身不加 [GenerateShape]）</summary>
public partial class PolyBox<T>
{
    public T? Value { get; set; }
}

/// <summary>封闭泛型的 witness（GenerateShapeFor 不接受开放泛型）</summary>
[GenerateShapeFor<PolyBox<int>>]
public partial class PolyWitness;

/// <summary>PolyType POC：验证形状可用、能读取属性元数据</summary>
public class PolyTypeSampleTests
{
    [Fact]
    public void Shape_Exposes_Properties()
    {
        var shape = TypeShapeResolver.Resolve<PolySampleDto>();
        var obj = Assert.IsAssignableFrom<IObjectTypeShape<PolySampleDto>>(shape);

        var names = obj.Properties.Select(p => p.Name).OrderBy(x => x, StringComparer.Ordinal).ToArray();
        Assert.Equal(new[] { "Age", "Name" }, names);
    }

    [Fact]
    public void Shape_Exposes_Property_Types()
    {
        var obj = (IObjectTypeShape<PolySampleDto>)TypeShapeResolver.Resolve<PolySampleDto>();
        var nameProp = obj.Properties.Single(p => p.Name == "Name");
        Assert.Equal(typeof(string), nameProp.PropertyType.Type);
    }

    [Fact]
    public void Generic_Shape_Resolves()
    {
        var obj = Assert.IsAssignableFrom<IObjectTypeShape<PolyBox<int>>>(
            TypeShapeResolver.Resolve<PolyBox<int>, PolyWitness>());
        Assert.Contains(obj.Properties, p => p.Name == "Value");
    }
}
