/**
 * 权限枚举
 */
const ACCESS_ENUM = {
  NOT_LOGIN: "notLogin", // 未登录可访问
  USER: "user",          // 登录用户可访问
  ADMIN: "admin",        // 管理员可访问
} as const;

export type ACCESS_TYPE = typeof ACCESS_ENUM[keyof typeof ACCESS_ENUM];

export default ACCESS_ENUM;
