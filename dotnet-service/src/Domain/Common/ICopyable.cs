namespace Domain.Common;

/// <summary>
/// 可自克隆（版本化“关旧开新”时用于生成新版本行）。
/// 由**每个实体自带**实现：内嵌一个 Mapperly 映射器（`[Mapper(UseDeepCloning = true)]`，
/// 否则同类型映射会退化为 `return source;` 而非克隆）。
/// 泛型参数为实体自身（如 <c>ICopyable&lt;Department&gt;</c>）。
/// </summary>
public interface ICopyable<T>
{
    /// <summary>生成一个与当前实例同类型的副本（版本字段由仓储再重置/继承）</summary>
    T Copy();
}
