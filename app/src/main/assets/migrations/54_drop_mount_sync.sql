-- 54: 工作区挂载同步功能退役（Sivir 轻量化改造）
-- 1) DROP 挂载同步表 remote_mounts（同步引擎 / FTP 服务端 / 挂载跟随逻辑随本刀删除）。
-- 2) 连接通道收缩为纯 SFTP：重建 remote_connections 去掉 protocol 列（SQLite 旧版无 DROP COLUMN），
--    FTP / 本地类型的存量连接随迁移淘汰，SFTP 连接原样保留。
DROP TABLE IF EXISTS remote_mounts;
CREATE TABLE remote_connections_new (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, host TEXT NOT NULL, port INTEGER NOT NULL, username TEXT NOT NULL, authType TEXT NOT NULL, authData TEXT NOT NULL, passphrase TEXT, created_at INTEGER NOT NULL);
INSERT INTO remote_connections_new (id, name, host, port, username, authType, authData, passphrase, created_at) SELECT id, name, host, port, username, authType, authData, passphrase, created_at FROM remote_connections WHERE protocol = 'SFTP';
DROP TABLE remote_connections;
ALTER TABLE remote_connections_new RENAME TO remote_connections;
