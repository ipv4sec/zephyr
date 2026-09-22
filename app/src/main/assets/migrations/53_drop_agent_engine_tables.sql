-- agent 引擎退役：DROP 全部 agent 引擎相关表。
-- 会话与消息（聊天 UI 已于 Sivir 改造中移除）、todo、检查点、LLM 调用记录随引擎一并退役；
-- ai_providers 表无消费者（provider 编辑页已删，引擎适配器已退役）。
-- 历史迁移文件保留不动（迁移按序重放，旧表建了又删，最终态即本文件）。
DROP TABLE IF EXISTS agent_messages;
DROP TABLE IF EXISTS chat_sessions;
DROP TABLE IF EXISTS todo_items;
DROP TABLE IF EXISTS session_checkpoints;
DROP TABLE IF EXISTS checkpoint_file_snapshots;
DROP TABLE IF EXISTS llm_call_records;
DROP TABLE IF EXISTS ai_providers;
