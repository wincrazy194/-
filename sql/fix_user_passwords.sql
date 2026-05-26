-- 修复 sys_user 密码：从 MD5 改为 BCrypt (对应明文 123456)
-- 所有现有用户密码统一更新为 BCrypt 哈希
UPDATE `sys_user` SET `password` = '$2a$10$uevCIamuwAdrZLcruXf0YOKHKLv8thaGi/LI2/G1ut.YV7VO77wUS';
