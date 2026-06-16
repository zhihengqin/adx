USE `adx`;

ALTER TABLE `adx_material`
    ADD COLUMN `video_width` INT NULL COMMENT '视频宽度' AFTER `video_link`,
    ADD COLUMN `video_height` INT NULL COMMENT '视频高度' AFTER `video_width`;

ALTER TABLE `adx_drama`
    ADD COLUMN `video_width` INT NULL COMMENT 'ADX 视频宽度' AFTER `video_link`,
    ADD COLUMN `video_height` INT NULL COMMENT 'ADX 视频高度' AFTER `video_width`;
