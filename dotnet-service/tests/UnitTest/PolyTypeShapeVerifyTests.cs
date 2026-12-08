using System.ComponentModel;
using Domain.Identity.Aggregates.MenuAggregate;
using PolyType;
using PolyType.Abstractions;

namespace UnitTest;

/// <summary>验证：真实实体/VO 的 [GenerateShape] 形状可解析，并能读取属性与特性元数据</summary>
public class PolyTypeShapeVerifyTests
{
    [Fact]
    public void Menu_Entity_Shape_Exposes_Properties()
    {
        var obj = Assert.IsAssignableFrom<IObjectTypeShape<Menu>>(TypeShapeResolver.Resolve<Menu>());
        var names = obj.Properties.Select(p => p.Name).ToHashSet();

        Assert.Contains("Name", names);      // 自身属性
        Assert.Contains("Deleted", names);   // 继承自 BaseEntity
        Assert.Contains("CreateTime", names);
    }

    [Fact]
    public void Menu_Entity_Property_Types()
    {
        var obj = (IObjectTypeShape<Menu>)TypeShapeResolver.Resolve<Menu>();
        var nameProp = obj.Properties.Single(p => p.Name == "Name");
        Assert.Equal(typeof(string), nameProp.PropertyType.Type);
    }

    [Fact]
    public void Vo_Shape_Exposes_Properties()
    {
        var shape = TypeShapeResolver.Resolve<Application.Audit.LoginHistory.Vo.LoginHistoryManageVo>();
        Assert.IsAssignableFrom<IObjectTypeShape<Application.Audit.LoginHistory.Vo.LoginHistoryManageVo>>(shape);
    }

    [Fact]
    public void Property_Description_Attribute_Is_Available()
    {
        var obj = (IObjectTypeShape<Menu>)TypeShapeResolver.Resolve<Menu>();
        var nameProp = obj.Properties.Single(p => p.Name == "Name");

        var desc = nameProp.AttributeProvider?
            .GetCustomAttributes(typeof(DescriptionAttribute), false)
            .Cast<DescriptionAttribute>()
            .FirstOrDefault()?.Description;

        Assert.False(string.IsNullOrEmpty(desc));
    }
}
