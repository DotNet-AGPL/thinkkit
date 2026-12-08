using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using Domain.Common;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Domain.Storage.Aggregates.PersonalFileAggregate;

/// <summary>个人文件实体 - 聚合根</summary>
[Description("个人文件实体 - 聚合根")]
[GenerateShape]
public partial class PersonalFile : BaseEntity, ICopyable<PersonalFile>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(PersonalFile))]
    public PersonalFile() { }

    /// <summary>版本化：生成同型副本（关旧开新用；非反射，AOT 安全）</summary>
    public PersonalFile Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial PersonalFile Copy(PersonalFile source);
    }

    /// <summary>文件（通用文件上传控件 JSON）</summary>
    [Description("文件")]
    public string? FileData { get; set; }
}
