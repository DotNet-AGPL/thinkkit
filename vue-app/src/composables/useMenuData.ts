import { onMounted, ref } from 'vue'
import { getNavMenus } from '@/api/sysModule/menu'
import type { MenuManageVo } from '@/types/sysModule/menu'

/**
 * 菜单数据（模块级共享状态）
 * 多处调用 useMenuData() 共享同一份状态
 */
export const menuData = ref<MenuManageVo.Nav[]>([])

/**
 * 加载菜单数据（每次调用都重新拉取，保证数据实时）
 */
const loadMenuData = async () => {
    const data = await getNavMenus()
    menuData.value = data || []
}

/**
 * 菜单数据组合式函数
 * 从后端 /menu/nav 接口获取菜单数据
 * 组件挂载时加载，多处调用共享同一份状态
 */
export function useMenuData() {
    onMounted(() => {
        loadMenuData()
    })

    return {
        menuData
    }
}
