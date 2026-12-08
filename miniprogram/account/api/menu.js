/**
 * 菜单相关API
 */
const request = require('../utils/request')

/**
 * 获取当前用户菜单树
 */
const getCurrentUserMenuTree = () => {
  return request.get('/menu/user')
}

/**
 * 获取导航菜单
 */
const getNavMenu = () => {
  return request.get('/menu/nav')
}

/**
 * 根据父菜单ID获取子菜单
 * @param {number} parentId 父菜单ID
 */
const getChildrenByParentId = (parentId) => {
  return request.get(`/menu/children/${parentId}`)
}

module.exports = {
  getCurrentUserMenuTree,
  getNavMenu,
  getChildrenByParentId
}
