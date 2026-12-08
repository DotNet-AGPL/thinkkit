using Riok.Mapperly.Abstractions;
using MenuEntity = Domain.Identity.Aggregates.MenuAggregate.Menu;
using PolyType;

namespace Application.Identity.Menus.Vo;

/// <summary>菜单管理页 - 视图对象</summary>
[GenerateShape]
public partial class MenuManageVo
{
    /// <summary>菜单树视图对象（对应前端 MenuVO）</summary>
    [GenerateShape]
    public partial class MenuVo
    {
        public string Code { get; set; } = string.Empty;
        public string Name { get; set; } = string.Empty;
        public string? Description { get; set; }
        public string? ParentCode { get; set; }
        public string? ParentName { get; set; }
        public string? Ancestors { get; set; }
        public string MenuType { get; set; } = string.Empty;
        public int Sort { get; set; }
        public string? Path { get; set; }
        public bool Status { get; set; }
        public string? Icon { get; set; }
        public string? Permission { get; set; }
        public DateTime CreateTime { get; set; }
        public DateTime UpdateTime { get; set; }
        public string? CreateByCode { get; set; }
        public string? UpdateByCode { get; set; }
        public List<MenuVo>? Children { get; set; }
        public bool HasChildren { get; set; }

        public static MenuVo From(MenuEntity m) => Mapper.Map(m);

        /// <summary>把扁平菜单列表组装成树（按 ParentCode 分组，根节点 ParentCode 为空）</summary>
        public static List<MenuVo> BuildTree(IEnumerable<MenuEntity> menus)
        {
            var nodes = menus.OrderBy(m => m.Sort).ToList();
            if (nodes.Count == 0)
                return new List<MenuVo>();

            var voByCode = nodes.ToDictionary(m => m.Code, From);
            var nameByCode = nodes.ToDictionary(m => m.Code, m => m.Name);

            var childrenMap = nodes
                .GroupBy(m => string.IsNullOrEmpty(m.ParentCode) ? string.Empty : m.ParentCode!)
                .ToDictionary(g => g.Key, g => g.ToList());

            foreach (var menu in nodes)
            {
                var vo = voByCode[menu.Code];
                if (!string.IsNullOrEmpty(menu.ParentCode) && nameByCode.TryGetValue(menu.ParentCode!, out var parentName))
                    vo.ParentName = parentName;

                if (childrenMap.TryGetValue(menu.Code, out var children) && children.Count > 0)
                {
                    vo.Children = children.Select(c => voByCode[c.Code]).ToList();
                    vo.HasChildren = true;
                }
            }

            var roots = childrenMap.TryGetValue(string.Empty, out var rootMenus) ? rootMenus : new List<MenuEntity>();
            return roots.Select(r => voByCode[r.Code]).ToList();
        }

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            [MapProperty(nameof(MenuEntity.MenuType), nameof(MenuVo.MenuType), Use = nameof(MenuTypeToString))]
            // ParentName/Children/HasChildren 为树结构富集字段（实体无同名成员，由查询后组装）：
            // 该映射声明为"部分映射"，不参与目标全量校验
            [MapperRequiredMapping(RequiredMappingStrategy.None)]
            public static partial MenuVo Map(MenuEntity m);

            private static string MenuTypeToString(MenuEntity.MenuTypeEnum value) => value.ToString();
        }
        #endregion
    }

    /// <summary>菜单列表视图对象（扁平，对应前端 MenuListVO）</summary>
    [GenerateShape]
    public partial class ListVo
    {
        public string Code { get; set; } = string.Empty;
        public string Name { get; set; } = string.Empty;
        public string? Description { get; set; }
        public string? ParentCode { get; set; }
        public string? ParentName { get; set; }
        public string? Ancestors { get; set; }
        public string MenuType { get; set; } = string.Empty;
        public int Sort { get; set; }
        public string? Path { get; set; }
        public bool Status { get; set; }
        public string? Icon { get; set; }
        public string? Permission { get; set; }
        public DateTime CreateTime { get; set; }
        public DateTime UpdateTime { get; set; }
        public string? CreateByCode { get; set; }
        public string? UpdateByCode { get; set; }

        public static ListVo From(MenuEntity m) => Mapper.Map(m);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            [MapperIgnoreTarget(nameof(ListVo.ParentName))]
            [MapProperty(nameof(MenuEntity.MenuType), nameof(ListVo.MenuType), Use = nameof(MenuTypeToString))]
            public static partial ListVo Map(MenuEntity m);

            private static string MenuTypeToString(MenuEntity.MenuTypeEnum value) => value.ToString();
        }
        #endregion
    }

    /// <summary>导航菜单项（对应前端 MenuItem）</summary>
    [GenerateShape]
    public partial class NavVo
    {
        /// <summary>菜单编码（业务标识）</summary>
        public string Code { get; set; } = string.Empty;

        /// <summary>菜单名称</summary>
        public string Name { get; set; } = string.Empty;

        /// <summary>菜单图标</summary>
        public string? Icon { get; set; }

        /// <summary>路由路径</summary>
        public string? Path { get; set; }

        /// <summary>子菜单列表</summary>
        public List<NavVo>? Children { get; set; }

        /// <summary>由菜单实体构建导航节点（子节点由树构建过程填充）</summary>
        public static NavVo From(MenuEntity m) => Mapper.From(m);

        /// <summary>
        /// 把扁平菜单列表组装成导航树：排除按钮类型，按 ParentCode 分组，根节点 ParentCode 为空。
        /// </summary>
        public static List<NavVo> BuildTree(IEnumerable<MenuEntity> menus)
        {
            var nodes = menus
                .Where(m => m.MenuType != MenuEntity.MenuTypeEnum.BUTTON)
                .OrderBy(m => m.Sort)
                .ToList();

            if (nodes.Count == 0)
                return new List<NavVo>();

            var childrenMap = nodes
                .GroupBy(m => string.IsNullOrEmpty(m.ParentCode) ? string.Empty : m.ParentCode!)
                .ToDictionary(g => g.Key, g => g.ToList());

            var voByCode = nodes.ToDictionary(m => m.Code, From);

            foreach (var menu in nodes)
            {
                if (childrenMap.TryGetValue(menu.Code, out var childMenus))
                    voByCode[menu.Code].Children = childMenus.Select(c => voByCode[c.Code]).ToList();
            }

            return childrenMap.TryGetValue(string.Empty, out var rootMenus)
                ? rootMenus.Select(m => voByCode[m.Code]).ToList()
                : new List<NavVo>();
        }

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            // Children 由树构建过程填充（不参与目标全量校验）
            [MapperRequiredMapping(RequiredMappingStrategy.None)]
            public static partial NavVo From(MenuEntity m);
        }
        #endregion
    }
}
