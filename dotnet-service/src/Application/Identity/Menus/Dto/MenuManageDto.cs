using Riok.Mapperly.Abstractions;
using MenuEntity = Domain.Identity.Aggregates.MenuAggregate.Menu;
using PolyType;

namespace Application.Identity.Menus.Dto;

/// <summary>菜单管理页 - 入参 DTO</summary>
[GenerateShape]
public partial class MenuManageDto
{
    /// <summary>菜单创建/更新请求（对应前端 MenuDTO）</summary>
    [GenerateShape]
    public partial class SaveDto
    {
        public string? Code { get; set; }
        public string Name { get; set; } = string.Empty;
        public string? Description { get; set; }
        public string? ParentCode { get; set; }
        public string MenuType { get; set; } = "MENU";
        public int? Sort { get; set; }
        public string? Path { get; set; }
        public bool? Status { get; set; }
        public string? Icon { get; set; }
        public string? Permission { get; set; }

        public MenuEntity ToEntity()
        {
            var menu = Mapper.Create(this);
            menu.Code = string.IsNullOrWhiteSpace(Code) ? menu.GenerateCode() : Code!;
            menu.MenuType = MenuEntity.ParseMenuType(MenuType) ?? MenuEntity.MenuTypeEnum.MENU;
            menu.Sort = Sort ?? 0;
            menu.Status = Status ?? true;
            return menu;
        }

        public void ApplyTo(MenuEntity menu)
        {
            Mapper.Apply(this, menu);
            menu.MenuType = MenuEntity.ParseMenuType(MenuType) ?? menu.MenuType;
            if (Sort.HasValue) menu.Sort = Sort.Value;
            if (Status.HasValue) menu.Status = Status.Value;
        }

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Source)]
        private static partial class Mapper
        {
            [MapperIgnoreSource(nameof(SaveDto.Code))]
            [MapperIgnoreSource(nameof(SaveDto.MenuType))]
            [MapperIgnoreSource(nameof(SaveDto.Sort))]
            [MapperIgnoreSource(nameof(SaveDto.Status))]
            public static partial MenuEntity Create(SaveDto dto);

            [MapperIgnoreSource(nameof(SaveDto.Code))]
            [MapperIgnoreSource(nameof(SaveDto.MenuType))]
            [MapperIgnoreSource(nameof(SaveDto.Sort))]
            [MapperIgnoreSource(nameof(SaveDto.Status))]
            public static partial void Apply(SaveDto dto, MenuEntity menu);
        }
        #endregion
    }
}
