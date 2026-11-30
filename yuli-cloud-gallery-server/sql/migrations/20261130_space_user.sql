-- 增量升级。先选定目标库、备份并核对已有 space_user 的列、索引及重复关系。
-- 已有表必须与 create_table.sql 的成员表结构兼容，且 (spaceId,userId) 唯一。
-- 已有表结构有差异时先按实际差异制定迁移；本脚本保留已有关系及角色。
-- 如已有成员表，先运行以下只读核对。任何重复或所有者角色异常须先评审修复，再启用新版。
-- SHOW CREATE TABLE space_user;
-- SELECT spaceId, userId, COUNT(*) FROM space_user GROUP BY spaceId, userId HAVING COUNT(*) > 1;
-- SELECT s.id, s.userId, su.spaceRole FROM space s JOIN space_user su
-- ON su.spaceId = s.id AND su.userId = s.userId
-- WHERE s.spaceType = 1 AND s.isDelete = 0 AND (su.spaceRole IS NULL OR su.spaceRole <> 'admin');
CREATE TABLE IF NOT EXISTS space_user (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    spaceId BIGINT NOT NULL,
    userId BIGINT NOT NULL,
    spaceRole VARCHAR(32) NOT NULL DEFAULT 'viewer',
    createTime DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updateTime DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_space_user (spaceId, userId),
    KEY idx_space_user_user (userId)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='团队空间成员';

-- 只为存量团队补缺失的创建者关系；重复执行时跳过已有关系。
INSERT INTO space_user (spaceId, userId, spaceRole)
SELECT s.id, s.userId, 'admin'
FROM space s
WHERE s.isDelete = 0 AND s.spaceType = 1
  AND NOT EXISTS (SELECT 1 FROM space_user su WHERE su.spaceId = s.id AND su.userId = s.userId);
