-- ============================================================================
-- ThinkKit 数据库初始化脚本（SQLite）
-- 系统表 + 种子基线：首次启动自动执行；重置数据库 = 删除 data/thinkkit.db* 后重启
-- 新业务模块建表：java-service/sql/V{version}__create_{module}_tables.sql（手工执行，不追加本文件）
--
-- 本文件由 Java 实体反向生成，以实体为唯一来源：
--   * 表/列集合 = BaseEntity 公共字段 + 各实体 private 字段（@TableField(exist=false) 除外）
--   * 列名优先取 @TableField 显式值，其余 camelCase -> snake_case
--   * .NET 版对齐：create_by_code / update_by_code / password_hash / phone_number 等
--   * 与 .NET 版相比，sys_user 不含 ASP.NET Identity 的 10 个框架列（按需保留 Java 现状）
--
-- 幂等：DDL 使用 IF NOT EXISTS；种子使用条件插入 / UPDATE 兜底，可安全重复执行。
-- ============================================================================

-- ==================== 表结构（按实体生成） ====================
-- ---------------------------- biz_file ----------------------------
CREATE TABLE IF NOT EXISTS biz_file (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    file_data TEXT DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- personal_file ----------------------------
CREATE TABLE IF NOT EXISTS personal_file (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    file_data TEXT DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_ai_chat ----------------------------
CREATE TABLE IF NOT EXISTS sys_ai_chat (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_code TEXT DEFAULT NULL,
    session_id TEXT DEFAULT NULL,
    question TEXT DEFAULT NULL,
    answer TEXT DEFAULT NULL,
    tool_calls TEXT DEFAULT NULL,
    model TEXT DEFAULT NULL,
    provider_code TEXT DEFAULT NULL,
    prompt_tokens INTEGER DEFAULT NULL,
    completion_tokens INTEGER DEFAULT NULL,
    cached_tokens INTEGER DEFAULT NULL,
    error_code TEXT DEFAULT NULL,
    first_token_ms INTEGER DEFAULT NULL,
    duration_ms INTEGER DEFAULT NULL,
    status TEXT DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_ai_conversation ----------------------------
CREATE TABLE IF NOT EXISTS sys_ai_conversation (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    session_id TEXT DEFAULT NULL,
    user_code TEXT DEFAULT NULL,
    title TEXT DEFAULT NULL,
    pinned INTEGER DEFAULT NULL,
    context TEXT DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_ai_provider ----------------------------
CREATE TABLE IF NOT EXISTS sys_ai_provider (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT DEFAULT NULL,
    session_header TEXT DEFAULT NULL,
    base_url TEXT DEFAULT NULL,
    model TEXT DEFAULT NULL,
    api_key TEXT DEFAULT NULL,
    max_concurrency INTEGER DEFAULT NULL,
    hit_rate INTEGER DEFAULT NULL,
    max_output_tokens INTEGER DEFAULT NULL,
    cooldown_seconds INTEGER DEFAULT NULL,
    extra_headers TEXT DEFAULT NULL,
    enabled INTEGER DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_bi_query_history ----------------------------
CREATE TABLE IF NOT EXISTS sys_bi_query_history (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    report_code TEXT DEFAULT NULL,
    report_name TEXT DEFAULT NULL,
    data_table_name TEXT DEFAULT NULL,
    table_name TEXT DEFAULT NULL,
    query_user_code TEXT DEFAULT NULL,
    query_user_name TEXT DEFAULT NULL,
    query_dept_code TEXT DEFAULT NULL,
    query_dept_name TEXT DEFAULT NULL,
    query_params TEXT DEFAULT NULL,
    query_sql TEXT DEFAULT NULL,
    start_time TEXT DEFAULT NULL,
    end_time TEXT DEFAULT NULL,
    execution_time INTEGER DEFAULT NULL,
    query_result TEXT DEFAULT NULL,
    result_count INTEGER DEFAULT NULL,
    error_message TEXT DEFAULT NULL,
    is_export INTEGER DEFAULT NULL,
    export_format TEXT DEFAULT NULL,
    export_rows INTEGER DEFAULT NULL,
    export_time TEXT DEFAULT NULL,
    client_ip TEXT DEFAULT NULL,
    user_agent TEXT DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_bi_report ----------------------------
CREATE TABLE IF NOT EXISTS sys_bi_report (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    report_name TEXT DEFAULT NULL,
    report_type TEXT DEFAULT NULL,
    report_icon TEXT DEFAULT NULL,
    description TEXT DEFAULT NULL,
    data_table_name TEXT DEFAULT NULL,
    menu_code TEXT DEFAULT NULL,
    table_name TEXT DEFAULT NULL,
    query_sql TEXT DEFAULT NULL,
    query_fields TEXT DEFAULT NULL,
    query_joins TEXT DEFAULT NULL,
    query_where TEXT DEFAULT NULL,
    query_group_by TEXT DEFAULT NULL,
    query_having TEXT DEFAULT NULL,
    query_order_by TEXT DEFAULT NULL,
    query_params TEXT DEFAULT NULL,
    query_timeout INTEGER DEFAULT NULL,
    cache_enabled INTEGER DEFAULT NULL,
    cache_duration INTEGER DEFAULT NULL,
    display_config TEXT DEFAULT NULL,
    filter_config TEXT DEFAULT NULL,
    pagination_enabled INTEGER DEFAULT NULL,
    page_size INTEGER DEFAULT NULL,
    max_page_size INTEGER DEFAULT NULL,
    export_enabled INTEGER DEFAULT NULL,
    export_formats TEXT DEFAULT NULL,
    export_max_rows INTEGER DEFAULT NULL,
    sort INTEGER DEFAULT NULL,
    status TEXT DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_department ----------------------------
CREATE TABLE IF NOT EXISTS sys_department (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT DEFAULT NULL,
    parent_code TEXT DEFAULT NULL,
    ancestors TEXT DEFAULT NULL,
    is_master_org INTEGER DEFAULT NULL,
    org_type TEXT DEFAULT NULL,
    leader_code TEXT DEFAULT NULL,
    leader_name TEXT DEFAULT NULL,
    phone TEXT DEFAULT NULL,
    email TEXT DEFAULT NULL,
    address TEXT DEFAULT NULL,
    status TEXT DEFAULT NULL,
    sort INTEGER DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_entity_meta ----------------------------
CREATE TABLE IF NOT EXISTS sys_entity_meta (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    entity_class TEXT DEFAULT NULL,
    entity_name TEXT DEFAULT NULL,
    entity_desc TEXT DEFAULT NULL,
    table_name TEXT DEFAULT NULL,
    field_name TEXT DEFAULT NULL,
    field_desc TEXT DEFAULT NULL,
    field_type TEXT DEFAULT NULL,
    column_name TEXT DEFAULT NULL,
    is_primary_key INTEGER DEFAULT NULL,
    is_logic_delete INTEGER DEFAULT NULL,
    fill_strategy TEXT DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_file ----------------------------
CREATE TABLE IF NOT EXISTS sys_file (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    file_name TEXT DEFAULT NULL,
    file_path TEXT DEFAULT NULL,
    file_size INTEGER DEFAULT NULL,
    file_type TEXT DEFAULT NULL,
    original_file_name TEXT DEFAULT NULL,
    file_extension TEXT DEFAULT NULL,
    file_md5 TEXT DEFAULT NULL,
    storage_type TEXT DEFAULT NULL,
    download_count INTEGER DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_menus ----------------------------
CREATE TABLE IF NOT EXISTS sys_menus (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT DEFAULT NULL,
    description TEXT DEFAULT NULL,
    parent_code TEXT DEFAULT NULL,
    ancestors TEXT DEFAULT NULL,
    menu_type TEXT DEFAULT NULL,
    sort INTEGER DEFAULT NULL,
    path TEXT DEFAULT NULL,
    status INTEGER DEFAULT NULL,
    icon TEXT DEFAULT NULL,
    permission TEXT DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_notice ----------------------------
CREATE TABLE IF NOT EXISTS sys_notice (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    title TEXT DEFAULT NULL,
    content TEXT DEFAULT NULL,
    notice_type TEXT DEFAULT NULL,
    level TEXT DEFAULT NULL,
    is_top INTEGER DEFAULT NULL,
    sort INTEGER DEFAULT NULL,
    status INTEGER DEFAULT NULL,
    publish_time TEXT DEFAULT NULL,
    expire_time TEXT DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_operation_config ----------------------------
CREATE TABLE IF NOT EXISTS sys_operation_config (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    table_name TEXT DEFAULT NULL,
    table_comment TEXT DEFAULT NULL,
    entity_class TEXT DEFAULT NULL,
    intercept_enabled INTEGER DEFAULT NULL,
    intercept_operations TEXT DEFAULT NULL,
    pk_column TEXT DEFAULT NULL,
    pk_type TEXT DEFAULT NULL,
    biz_key_column TEXT DEFAULT NULL,
    biz_key_name TEXT DEFAULT NULL,
    ignore_columns TEXT DEFAULT NULL,
    sensitive_columns TEXT DEFAULT NULL,
    ext_config TEXT DEFAULT NULL,
    table_sort INTEGER DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_operation_log ----------------------------
CREATE TABLE IF NOT EXISTS sys_operation_log (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    operation_type TEXT DEFAULT NULL,
    operation_desc TEXT DEFAULT NULL,
    target_table TEXT DEFAULT NULL,
    target_record_id TEXT DEFAULT NULL,
    target_record_name TEXT DEFAULT NULL,
    request_method TEXT DEFAULT NULL,
    request_url TEXT DEFAULT NULL,
    request_params TEXT DEFAULT NULL,
    request_body TEXT DEFAULT NULL,
    response_code INTEGER DEFAULT NULL,
    response_msg TEXT DEFAULT NULL,
    execution_time INTEGER DEFAULT NULL,
    ip_address TEXT DEFAULT NULL,
    location TEXT DEFAULT NULL,
    user_agent TEXT DEFAULT NULL,
    operator_code TEXT DEFAULT NULL,
    operator_name TEXT DEFAULT NULL,
    operator_dept_name TEXT DEFAULT NULL,
    change_count INTEGER DEFAULT NULL,
    config_table_name TEXT DEFAULT NULL,
    sql_statement TEXT DEFAULT NULL,
    sql_type TEXT DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_operation_log_detail ----------------------------
CREATE TABLE IF NOT EXISTS sys_operation_log_detail (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    operation_log_id INTEGER DEFAULT NULL,
    table_name TEXT DEFAULT NULL,
    record_id TEXT DEFAULT NULL,
    field_name TEXT DEFAULT NULL,
    field_desc TEXT DEFAULT NULL,
    old_value TEXT DEFAULT NULL,
    new_value TEXT DEFAULT NULL,
    change_type INTEGER DEFAULT NULL,
    column_name TEXT DEFAULT NULL,
    display_name TEXT DEFAULT NULL,
    old_value_display TEXT DEFAULT NULL,
    new_value_display TEXT DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_post ----------------------------
CREATE TABLE IF NOT EXISTS sys_post (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    dept_code TEXT DEFAULT NULL,
    name TEXT DEFAULT NULL,
    category TEXT DEFAULT NULL,
    level TEXT DEFAULT NULL,
    sort INTEGER DEFAULT NULL,
    status TEXT DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_role ----------------------------
CREATE TABLE IF NOT EXISTS sys_role (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT DEFAULT NULL,
    description TEXT DEFAULT NULL,
    status INTEGER DEFAULT NULL,
    sort INTEGER DEFAULT NULL,
    home_menu_code TEXT DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_role_member ----------------------------
CREATE TABLE IF NOT EXISTS sys_role_member (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    role_code TEXT DEFAULT NULL,
    member_code TEXT DEFAULT NULL,
    member_type TEXT DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_role_menu ----------------------------
CREATE TABLE IF NOT EXISTS sys_role_menu (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    role_code TEXT DEFAULT NULL,
    menu_code TEXT DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_user ----------------------------
CREATE TABLE IF NOT EXISTS sys_user (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT DEFAULT NULL,
    password_hash TEXT DEFAULT NULL,
    email TEXT DEFAULT NULL,
    phone_number TEXT DEFAULT NULL,
    nickname TEXT DEFAULT NULL,
    gender TEXT DEFAULT NULL,
    last_login_time TEXT DEFAULT NULL,
    last_login_ip TEXT DEFAULT NULL,
    status TEXT DEFAULT NULL,
    is_admin INTEGER DEFAULT NULL,
    is_init_pwd INTEGER DEFAULT NULL,
    remarks TEXT DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_user_department ----------------------------
CREATE TABLE IF NOT EXISTS sys_user_department (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_code TEXT DEFAULT NULL,
    dept_code TEXT DEFAULT NULL,
    org_code TEXT DEFAULT NULL,
    post_code TEXT DEFAULT NULL,
    is_main INTEGER DEFAULT NULL,
    post_name TEXT DEFAULT NULL,
    direct_superior_code TEXT DEFAULT NULL,
    sort INTEGER DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

-- ---------------------------- sys_user_login_history ----------------------------
CREATE TABLE IF NOT EXISTS sys_user_login_history (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_code TEXT DEFAULT NULL,
    username TEXT DEFAULT NULL,
    phone TEXT DEFAULT NULL,
    login_time TEXT DEFAULT NULL,
    ip_address TEXT DEFAULT NULL,
    location TEXT DEFAULT NULL,
    browser TEXT DEFAULT NULL,
    browser_version TEXT DEFAULT NULL,
    os TEXT DEFAULT NULL,
    operating_system TEXT DEFAULT NULL,
    device_type TEXT DEFAULT NULL,
    login_status TEXT DEFAULT NULL,
    fail_reason TEXT DEFAULT NULL,
    logout_time TEXT DEFAULT NULL,
    token_id TEXT DEFAULT NULL,
    user_agent TEXT DEFAULT NULL,
    last_access_time TEXT DEFAULT NULL,
    token_expire_time TEXT DEFAULT NULL,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);


-- ==================== 索引（按实体生成的版本化唯一索引 + 业务索引） ====================
CREATE UNIQUE INDEX IF NOT EXISTS ux_biz_file_uid_open ON biz_file (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_biz_file_uid ON biz_file (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_personal_file_uid_open ON personal_file (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_personal_file_uid ON personal_file (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_ai_chat_uid_open ON sys_ai_chat (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_ai_chat_uid ON sys_ai_chat (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_ai_conversation_uid_open ON sys_ai_conversation (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_ai_conversation_uid ON sys_ai_conversation (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_ai_provider_uid_open ON sys_ai_provider (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_ai_provider_uid ON sys_ai_provider (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_bi_query_history_uid_open ON sys_bi_query_history (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_bi_query_history_uid ON sys_bi_query_history (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_bi_report_uid_open ON sys_bi_report (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_bi_report_uid ON sys_bi_report (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_department_uid_open ON sys_department (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_department_uid ON sys_department (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_entity_meta_uid_open ON sys_entity_meta (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_entity_meta_uid ON sys_entity_meta (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_file_uid_open ON sys_file (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_file_uid ON sys_file (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_menus_uid_open ON sys_menus (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_menus_uid ON sys_menus (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_notice_uid_open ON sys_notice (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_notice_uid ON sys_notice (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_operation_config_uid_open ON sys_operation_config (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_operation_config_uid ON sys_operation_config (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_operation_log_uid_open ON sys_operation_log (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_operation_log_uid ON sys_operation_log (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_operation_log_detail_uid_open ON sys_operation_log_detail (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_operation_log_detail_uid ON sys_operation_log_detail (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_post_uid_open ON sys_post (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_post_uid ON sys_post (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_role_uid_open ON sys_role (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_role_uid ON sys_role (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_role_member_uid_open ON sys_role_member (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_role_member_uid ON sys_role_member (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_role_menu_uid_open ON sys_role_menu (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_role_menu_uid ON sys_role_menu (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_user_uid_open ON sys_user (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_user_uid ON sys_user (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_user_department_uid_open ON sys_user_department (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_user_department_uid ON sys_user_department (uid);
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_user_login_history_uid_open ON sys_user_login_history (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_user_login_history_uid ON sys_user_login_history (uid);
-- 业务索引
CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_user_username_open ON sys_user (username) WHERE valid_to IS NULL AND deleted = 0;
CREATE INDEX IF NOT EXISTS ix_sys_user_department_user_code ON sys_user_department (user_code);
CREATE INDEX IF NOT EXISTS ix_sys_user_department_dept_code ON sys_user_department (dept_code);
CREATE INDEX IF NOT EXISTS idx_sys_notice_code ON sys_notice (code);
CREATE INDEX IF NOT EXISTS idx_sys_notice_status ON sys_notice (status);
CREATE INDEX IF NOT EXISTS idx_sys_notice_publish_time ON sys_notice (publish_time);
CREATE INDEX IF NOT EXISTS idx_biz_file_code ON biz_file (code);
CREATE INDEX IF NOT EXISTS idx_personal_file_code ON personal_file (code);

-- ---------------------------- sys_data_query_log ----------------------------
CREATE TABLE IF NOT EXISTS sys_data_query_log (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    operator_code TEXT DEFAULT NULL,
    operator_name TEXT DEFAULT NULL,
    sql_text TEXT DEFAULT NULL,
    statement_type TEXT DEFAULT NULL,
    target_table TEXT DEFAULT NULL,
    affected_rows INTEGER DEFAULT 0,
    duration_ms INTEGER DEFAULT 0,
    success INTEGER DEFAULT 0,
    error_message TEXT DEFAULT NULL,
    ip_address TEXT DEFAULT NULL,
    is_scd2_table INTEGER DEFAULT 0,
    code TEXT DEFAULT NULL,
    create_time TEXT DEFAULT NULL,
    update_time TEXT DEFAULT NULL,
    deleted INTEGER DEFAULT 0,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    uid TEXT DEFAULT NULL,
    valid_from TEXT DEFAULT NULL,
    valid_to TEXT DEFAULT NULL,
    remark TEXT DEFAULT NULL
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_data_query_log_uid_open ON sys_data_query_log (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_sys_data_query_log_create_time ON sys_data_query_log (create_time);
CREATE INDEX IF NOT EXISTS ix_sys_data_query_log_operator ON sys_data_query_log (operator_code);

-- ==================== 基础数据（与 .NET SeedData 对齐：仅 admin 用户） ====================
INSERT INTO sys_user (username, password_hash, email, phone_number, nickname, gender, status, is_admin, is_init_pwd, remarks, code, uid, valid_from, create_time, update_time, deleted)
SELECT 'admin', '$2a$10$F7syj.J76zRNC9sQ21RfN.XDibJitUedty1iGLPXaw160OGBT7ohq', 'admin@com', '13800138000', '系统管理员', 'MALE', 'ENABLED', 1, 0, NULL, 'ADMIN001', lower(hex(randomblob(16))), '2022-04-11 16:01:05', '2022-04-11 16:01:05', '2022-04-11 16:01:05', 0
WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE username = 'admin' AND valid_to IS NULL AND deleted = 0);

-- ==================== 菜单种子（与 .NET SeedData 严格一致，幂等） ====================
INSERT INTO sys_menus (uid, valid_from, code, name, parent_code, menu_type, sort, path, status, icon, permission, deleted, create_time, update_time)
SELECT lower(hex(randomblob(16))), datetime('now','localtime'), m.code, m.name, m.parent_code, m.menu_type, m.sort, m.path, 1, m.icon, m.permission, 0, datetime('now','localtime'), datetime('now','localtime')
FROM (
  SELECT 'HOME' code, '首页' name, '' parent_code, 'MENU' menu_type, 0 sort, 'home' path, 'HomeFilled' icon, NULL permission
  UNION ALL SELECT 'SYSTEM', '系统管理', '', 'DIRECTORY', 1, '', 'Setting', NULL
  UNION ALL SELECT 'LOG_AUDIT', '日志审计', '', 'DIRECTORY', 2, '', 'Document', NULL
  UNION ALL SELECT 'CONFIG', '配置管理', '', 'DIRECTORY', 3, '', 'Setting', NULL
  UNION ALL SELECT 'BI_REPORT', 'BI报表', '', 'DIRECTORY', 4, '', 'DataAnalysis', NULL
  UNION ALL SELECT 'FILE', '文件管理', '', 'DIRECTORY', 8, '', 'Folder', NULL
  UNION ALL SELECT 'AI_CENTER', '智能中心', '', 'DIRECTORY', 9, '', 'MagicStick', NULL
  UNION ALL SELECT 'SYS_USER_MANAGE', '用户管理', 'SYSTEM', 'MENU', 1, 'sys/SysUserManagement', 'UserFilled', 'sys:user'
  UNION ALL SELECT 'SYS_DEPT_MANAGE', '部门管理', 'SYSTEM', 'MENU', 2, 'sys/DepartmentManage', 'OfficeBuilding', 'sys:dept'
  UNION ALL SELECT 'SYS_PERM_MANAGE', '权限管理', 'SYSTEM', 'MENU', 3, 'sys/PermissionManage', 'Lock', 'sys:permission'
  UNION ALL SELECT 'SYS_MENU_MANAGE', '菜单管理', 'SYSTEM', 'MENU', 4, 'sys/MenuManage', 'Menu', 'sys:menu'
  UNION ALL SELECT 'SYS_NOTICE', '系统公告', 'SYSTEM', 'MENU', 5, 'sys/NoticeManage', 'Bell', 'sys:notice'
  UNION ALL SELECT 'SYS_DATA_MANAGE', '数据管理', 'SYSTEM', 'MENU', 6, 'sys/DataManage', 'Coin', 'sys:data'
  UNION ALL SELECT 'LOG_LOGIN', '登录日志', 'LOG_AUDIT', 'MENU', 1, 'sys/LoginHistoryManage', 'Clock', 'log:login'
  UNION ALL SELECT 'LOG_OPERATION', '操作记录查询', 'LOG_AUDIT', 'MENU', 2, 'sys/OperationLogManage', 'Document', 'log:operation'
  UNION ALL SELECT 'LOG_ONLINE', '在线用户', 'LOG_AUDIT', 'MENU', 3, 'sys/OnlineUserManage', 'User', 'log:online'
  UNION ALL SELECT 'CFG_ENTITY_META', '实体元数据', 'CONFIG', 'MENU', 1, 'sys/EntityMetaManage', 'Document', 'cfg:entity-meta'
  UNION ALL SELECT 'CFG_OPERATION', '操作记录配置', 'CONFIG', 'MENU', 2, 'sys/OperationConfigManage', 'Lock', 'cfg:operation'
  UNION ALL SELECT 'BI_CONFIG', 'BI报表配置', 'BI_REPORT', 'MENU', 1, 'sys/BiReportManage', 'DataAnalysis', 'bi:report:config'
  UNION ALL SELECT 'BI_VIEW', 'BI报表查看', 'BI_REPORT', 'MENU', 2, 'sys/BiReportView', 'DataAnalysis', 'bi:report:view'
  UNION ALL SELECT 'FILE_BUSINESS', '业务文件', 'FILE', 'MENU', 1, 'file/BusinessFileManage', 'Document', 'file:business'
  UNION ALL SELECT 'FILE_PERSONAL', '个人文件', 'FILE', 'MENU', 2, 'file/PersonalFileManage', 'FolderOpened', 'file:personal'
  UNION ALL SELECT 'AI_ASSISTANT', '智能助手', 'AI_CENTER', 'MENU', 1, 'ai/AiAssistant', 'ChatDotRound', 'ai:assistant'
  UNION ALL SELECT 'AI_OPS', 'AI 运维', 'AI_CENTER', 'MENU', 2, 'ai/AiOps', 'Monitor', 'ai:ops'
  UNION ALL SELECT 'AI_PROVIDER', 'AI 模型配置', 'AI_CENTER', 'MENU', 3, 'ai/AiProvider', 'Key', 'ai:provider'
  UNION ALL SELECT 'SYS_USER_RESET_PWD', '重置密码', 'SYS_USER_MANAGE', 'BUTTON', 1, NULL, NULL, 'sys:user:reset-password'
  UNION ALL SELECT 'SYS_USER_DELETE', '删除用户', 'SYS_USER_MANAGE', 'BUTTON', 2, NULL, NULL, 'sys:user:delete'
  UNION ALL SELECT 'SYS_PERM_ASSIGN', '分配权限', 'SYS_PERM_MANAGE', 'BUTTON', 1, NULL, NULL, 'sys:permission:assign'
  UNION ALL SELECT 'LOG_FORCE_LOGOUT', '强制下线', 'LOG_LOGIN', 'BUTTON', 1, NULL, NULL, 'log:force-logout'
  UNION ALL SELECT 'SYS_DATA_WRITE', '执行写操作', 'SYS_DATA_MANAGE', 'BUTTON', 1, NULL, NULL, 'sys:data:write'
) m
WHERE NOT EXISTS (SELECT 1 FROM sys_menus x WHERE x.code = m.code AND x.valid_to IS NULL AND x.deleted = 0);
-- 按 .NET PermissionCodes 幂等纠正菜单权限码（历史库可能存有旧命名，如 system:user:reset-pwd）
UPDATE sys_menus SET permission = 'sys:user',             update_time = datetime('now','localtime') WHERE code = 'SYS_USER_MANAGE'      AND (permission IS NULL OR permission <> 'sys:user');
UPDATE sys_menus SET permission = 'sys:dept',             update_time = datetime('now','localtime') WHERE code = 'SYS_DEPT_MANAGE'      AND (permission IS NULL OR permission <> 'sys:dept');
UPDATE sys_menus SET permission = 'sys:permission',       update_time = datetime('now','localtime') WHERE code = 'SYS_PERM_MANAGE'      AND (permission IS NULL OR permission <> 'sys:permission');
UPDATE sys_menus SET permission = 'sys:menu',             update_time = datetime('now','localtime') WHERE code = 'SYS_MENU_MANAGE'      AND (permission IS NULL OR permission <> 'sys:menu');
UPDATE sys_menus SET permission = 'sys:notice',           update_time = datetime('now','localtime') WHERE code = 'SYS_NOTICE'           AND (permission IS NULL OR permission <> 'sys:notice');
UPDATE sys_menus SET permission = 'sys:data',             update_time = datetime('now','localtime') WHERE code = 'SYS_DATA_MANAGE'      AND (permission IS NULL OR permission <> 'sys:data');
UPDATE sys_menus SET permission = 'sys:data:write',       update_time = datetime('now','localtime') WHERE code = 'SYS_DATA_WRITE'       AND (permission IS NULL OR permission <> 'sys:data:write');
UPDATE sys_menus SET permission = 'log:login',            update_time = datetime('now','localtime') WHERE code = 'LOG_LOGIN'            AND (permission IS NULL OR permission <> 'log:login');
UPDATE sys_menus SET permission = 'log:operation',        update_time = datetime('now','localtime') WHERE code = 'LOG_OPERATION'        AND (permission IS NULL OR permission <> 'log:operation');
UPDATE sys_menus SET permission = 'log:online',           update_time = datetime('now','localtime') WHERE code = 'LOG_ONLINE'           AND (permission IS NULL OR permission <> 'log:online');
UPDATE sys_menus SET permission = 'cfg:entity-meta',      update_time = datetime('now','localtime') WHERE code = 'CFG_ENTITY_META'      AND (permission IS NULL OR permission <> 'cfg:entity-meta');
UPDATE sys_menus SET permission = 'cfg:operation',        update_time = datetime('now','localtime') WHERE code = 'CFG_OPERATION'        AND (permission IS NULL OR permission <> 'cfg:operation');
UPDATE sys_menus SET permission = 'bi:report:config',     update_time = datetime('now','localtime') WHERE code = 'BI_CONFIG'            AND (permission IS NULL OR permission <> 'bi:report:config');
UPDATE sys_menus SET permission = 'bi:report:view',       update_time = datetime('now','localtime') WHERE code = 'BI_VIEW'              AND (permission IS NULL OR permission <> 'bi:report:view');
UPDATE sys_menus SET permission = 'file:business',        update_time = datetime('now','localtime') WHERE code = 'FILE_BUSINESS'        AND (permission IS NULL OR permission <> 'file:business');
UPDATE sys_menus SET permission = 'file:personal',        update_time = datetime('now','localtime') WHERE code = 'FILE_PERSONAL'        AND (permission IS NULL OR permission <> 'file:personal');
UPDATE sys_menus SET permission = 'ai:assistant',         update_time = datetime('now','localtime') WHERE code = 'AI_ASSISTANT'         AND (permission IS NULL OR permission <> 'ai:assistant');
UPDATE sys_menus SET permission = 'ai:ops',               update_time = datetime('now','localtime') WHERE code = 'AI_OPS'               AND (permission IS NULL OR permission <> 'ai:ops');
UPDATE sys_menus SET permission = 'ai:provider',          update_time = datetime('now','localtime') WHERE code = 'AI_PROVIDER'          AND (permission IS NULL OR permission <> 'ai:provider');
UPDATE sys_menus SET permission = 'sys:user:reset-password', update_time = datetime('now','localtime') WHERE code = 'SYS_USER_RESET_PWD' AND (permission IS NULL OR permission <> 'sys:user:reset-password');
UPDATE sys_menus SET permission = 'sys:user:delete',      update_time = datetime('now','localtime') WHERE code = 'SYS_USER_DELETE'      AND (permission IS NULL OR permission <> 'sys:user:delete');
UPDATE sys_menus SET permission = 'sys:permission:assign', update_time = datetime('now','localtime') WHERE code = 'SYS_PERM_ASSIGN'     AND (permission IS NULL OR permission <> 'sys:permission:assign');
UPDATE sys_menus SET permission = 'log:force-logout',     update_time = datetime('now','localtime') WHERE code = 'LOG_FORCE_LOGOUT'    AND (permission IS NULL OR permission <> 'log:force-logout');
-- 对齐 .NET NormalizeMenuPathsAsync：去除前导斜杠
UPDATE sys_menus SET path = ltrim(path, '/'), update_time = datetime('now','localtime') WHERE path LIKE '/%';

-- ==================== 兼容回填（幂等） ====================
UPDATE sys_user SET uid = lower(hex(randomblob(16))) WHERE uid IS NULL;
UPDATE sys_user SET valid_from = COALESCE(create_time, datetime('now','localtime')) WHERE valid_from IS NULL;
UPDATE sys_user_department SET uid = lower(hex(randomblob(16))) WHERE uid IS NULL;
UPDATE sys_user_department SET valid_from = COALESCE(create_time, datetime('now','localtime')) WHERE valid_from IS NULL;
UPDATE sys_department SET uid = lower(hex(randomblob(16))) WHERE uid IS NULL;
UPDATE sys_department SET valid_from = COALESCE(create_time, datetime('now','localtime')) WHERE valid_from IS NULL;

