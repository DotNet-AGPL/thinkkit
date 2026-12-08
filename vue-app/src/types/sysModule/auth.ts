/**
 * 认证类型定义
 */

/** 登录请求参数 */
export interface LoginRequest {
  loginName: string
  password: string
}

/** 登录响应数据（对应后端 Auth/Dto/JwtResponse） */
export interface JwtResponse {
  token: string
  type: string
  userCode: string
  username: string
  nickname: string | null
  isAdmin: boolean
}

/** 修改密码请求参数 */
export interface ChangePasswordRequest {
  oldPassword: string
  newPassword: string
  confirmPassword: string
}

/** 更新个人资料请求参数 */
export interface UpdateProfileRequest {
  remarks?: string
}
