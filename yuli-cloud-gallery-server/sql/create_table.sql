create database if not exists `yuli_cloud_gallery` default character set utf8mb4 collate utf8mb4_unicode_ci;
USE `yuli_cloud_gallery`;

-- 用户表
create table if not exists user
(
    id           bigint auto_increment comment 'id' primary key,
    userAccount  varchar(256)                           not null comment '账号',
    userPassword varchar(512)                           not null comment '密码',
    userName     varchar(256)                           null comment '用户昵称',
    userAvatar   varchar(1024)                          null comment '用户头像',
    userProfile  varchar(512)                           null comment '用户简介',
    userRole     varchar(256) default 'user'            not null comment '用户角色：user/admin',
    editTime     datetime     default CURRENT_TIMESTAMP not null comment '编辑时间',
    createTime   datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime   datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete     tinyint      default 0                 not null comment '是否删除',
    UNIQUE KEY uk_userAccount (userAccount),
    INDEX idx_userName (userName)
    ) comment '用户' collate = utf8mb4_unicode_ci;


CREATE TABLE `picture` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
    `url` varchar(512) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '图片 url',
    `name` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '图片名称',
    `introduction` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '简介',
    `category` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '分类',
    `tags` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '标签（JSON 数组）',
    `picSize` bigint DEFAULT NULL COMMENT '图片体积',
    `picWidth` int DEFAULT NULL COMMENT '图片宽度',
    `picHeight` int DEFAULT NULL COMMENT '图片高度',
    `picScale` double DEFAULT NULL COMMENT '图片宽高比例',
    `picFormat` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '图片格式',
    `userId` bigint NOT NULL COMMENT '创建用户 id',
    `createTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `editTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '编辑时间',
    `updateTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `isDelete` tinyint NOT NULL DEFAULT '0' COMMENT '是否删除',
    `reviewStatus` int NOT NULL DEFAULT '0' COMMENT '审核状态：0-待审核; 1-通过; 2-拒绝',
    `reviewMessage` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '审核信息',
    `reviewerId` bigint DEFAULT NULL COMMENT '审核人 ID',
    `reviewTime` datetime DEFAULT NULL COMMENT '审核时间',
    `thumbnailUrl` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '缩略图 url',
    `spaceId` bigint DEFAULT NULL COMMENT '空间 id（为空表示公共空间）',
    `picColor` varchar(16) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '图片主色调',
    PRIMARY KEY (`id`),
    KEY `idx_name` (`name`),
    KEY `idx_introduction` (`introduction`),
    KEY `idx_category` (`category`),
    KEY `idx_tags` (`tags`),
    KEY `idx_userId` (`userId`),
    KEY `idx_reviewStatus` (`reviewStatus`),
    KEY `idx_spaceId` (`spaceId`)
) ENGINE=InnoDB AUTO_INCREMENT=2070454887451545603 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='图片';

CREATE TABLE `space` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
    `spaceName` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '空间名称',
    `spaceLevel` int DEFAULT '0' COMMENT '空间级别：0-普通版 1-专业版 2-旗舰版',
    `maxSize` bigint DEFAULT '0' COMMENT '空间图片的最大总大小',
    `maxCount` bigint DEFAULT '0' COMMENT '空间图片的最大数量',
    `totalSize` bigint DEFAULT '0' COMMENT '当前空间下图片的总大小',
    `totalCount` bigint DEFAULT '0' COMMENT '当前空间下的图片数量',
    `userId` bigint NOT NULL COMMENT '创建用户 id',
    `createTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `editTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '编辑时间',
    `updateTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `isDelete` tinyint NOT NULL DEFAULT '0' COMMENT '是否删除',
    `spaceType` int NOT NULL DEFAULT '0' COMMENT '空间类型：0-私有 1-团队',
    PRIMARY KEY (`id`),
    KEY `idx_userId` (`userId`),
    KEY `idx_spaceName` (`spaceName`),
    KEY `idx_spaceLevel` (`spaceLevel`),
    KEY `idx_spaceType` (`spaceType`)
) ENGINE=InnoDB AUTO_INCREMENT=2065640028805365762 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='空间';

-- 团队成员：每位用户在同一空间只有一个角色，用户索引用于查询“我的团队”。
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


