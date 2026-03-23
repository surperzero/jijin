-- ============================================
-- 闲牧(xianmu) 数据库初始化脚本
-- ============================================

-- 1. 用户库
CREATE DATABASE IF NOT EXISTS xianmu_user DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE xianmu_user;

CREATE TABLE IF NOT EXISTS t_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    nickname VARCHAR(50),
    phone VARCHAR(20) UNIQUE,
    email VARCHAR(100),
    avatar VARCHAR(255),
    gender TINYINT DEFAULT 0 COMMENT '0未知 1男 2女',
    risk_level TINYINT DEFAULT 0 COMMENT '0未评估 1保守 2稳健 3积极 4激进',
    status TINYINT DEFAULT 1 COMMENT '0禁用 1正常',
    role TINYINT DEFAULT 0 COMMENT '0普通用户 1管理员',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_phone(phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_user_settings (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL UNIQUE,
    push_enabled TINYINT DEFAULT 1,
    price_alert_enabled TINYINT DEFAULT 1,
    copy_trade_visible TINYINT DEFAULT 1 COMMENT '跟单是否公开',
    theme VARCHAR(20) DEFAULT 'light',
    language VARCHAR(10) DEFAULT 'zh-CN',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. 行情库
CREATE DATABASE IF NOT EXISTS xianmu_market DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE xianmu_market;

CREATE TABLE IF NOT EXISTS t_fund_info (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    fund_code VARCHAR(10) NOT NULL UNIQUE,
    fund_name VARCHAR(100) NOT NULL,
    fund_type VARCHAR(20) COMMENT '股票型/混合型/债券型/指数型/货币型',
    company VARCHAR(100),
    manager VARCHAR(50),
    establish_date DATE,
    fund_size DECIMAL(16,4) COMMENT '基金规模(亿)',
    nav DECIMAL(10,4) COMMENT '最新净值',
    nav_date DATE,
    day_growth DECIMAL(8,4) COMMENT '日涨幅%',
    week_growth DECIMAL(8,4),
    month_growth DECIMAL(8,4),
    year_growth DECIMAL(8,4),
    status TINYINT DEFAULT 1,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_fund_code(fund_code),
    INDEX idx_fund_type(fund_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_stock_info (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    stock_code VARCHAR(10) NOT NULL UNIQUE,
    stock_name VARCHAR(50) NOT NULL,
    market VARCHAR(10) COMMENT 'SH/SZ/BJ',
    sector VARCHAR(50) COMMENT '所属板块',
    industry VARCHAR(50) COMMENT '所属行业',
    current_price DECIMAL(10,4),
    change_pct DECIMAL(8,4) COMMENT '涨跌幅%',
    volume BIGINT COMMENT '成交量',
    turnover DECIMAL(16,2) COMMENT '成交额',
    market_cap DECIMAL(16,2) COMMENT '总市值(亿)',
    pe_ratio DECIMAL(10,2) COMMENT '市盈率',
    pb_ratio DECIMAL(10,2) COMMENT '市净率',
    status TINYINT DEFAULT 1,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_stock_code(stock_code),
    INDEX idx_sector(sector)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_kline_daily (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(10) NOT NULL,
    type TINYINT NOT NULL COMMENT '1基金 2股票',
    trade_date DATE NOT NULL,
    open_price DECIMAL(10,4),
    close_price DECIMAL(10,4),
    high_price DECIMAL(10,4),
    low_price DECIMAL(10,4),
    volume BIGINT,
    turnover DECIMAL(16,2),
    UNIQUE KEY uk_code_date(code, type, trade_date),
    INDEX idx_code_type(code, type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_fund_nav_history (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    fund_code VARCHAR(10) NOT NULL,
    nav_date DATE NOT NULL,
    nav DECIMAL(10,4) NOT NULL,
    acc_nav DECIMAL(10,4) COMMENT '累计净值',
    day_growth DECIMAL(8,4),
    UNIQUE KEY uk_fund_date(fund_code, nav_date),
    INDEX idx_fund_code(fund_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. 交易库
CREATE DATABASE IF NOT EXISTS xianmu_trade DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE xianmu_trade;

CREATE TABLE IF NOT EXISTS t_portfolio (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    name VARCHAR(50) NOT NULL,
    description VARCHAR(200),
    type TINYINT DEFAULT 1 COMMENT '1自建 2跟单 3目标 4家庭',
    initial_amount DECIMAL(16,2) DEFAULT 0,
    total_amount DECIMAL(16,2) DEFAULT 0 COMMENT '当前总资产',
    total_profit DECIMAL(16,2) DEFAULT 0,
    profit_rate DECIMAL(8,4) DEFAULT 0,
    visibility TINYINT DEFAULT 0 COMMENT '0私密 1公开',
    goal_id BIGINT DEFAULT NULL COMMENT '关联目标ID',
    status TINYINT DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_position (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    portfolio_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    code VARCHAR(10) NOT NULL,
    name VARCHAR(50),
    type TINYINT COMMENT '1基金 2股票',
    quantity DECIMAL(16,4) DEFAULT 0,
    avg_cost DECIMAL(10,4),
    current_price DECIMAL(10,4),
    market_value DECIMAL(16,2),
    profit DECIMAL(16,2) DEFAULT 0,
    profit_rate DECIMAL(8,4) DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_portfolio(portfolio_id),
    INDEX idx_user(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_trade_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(32) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    portfolio_id BIGINT NOT NULL,
    code VARCHAR(10) NOT NULL,
    name VARCHAR(50),
    type TINYINT COMMENT '1基金 2股票',
    direction TINYINT COMMENT '1买入 2卖出',
    quantity DECIMAL(16,4),
    price DECIMAL(10,4),
    amount DECIMAL(16,2),
    status TINYINT DEFAULT 1 COMMENT '1待成交 2已成交 3已撤单',
    source TINYINT DEFAULT 1 COMMENT '1手动 2跟单 3定投',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user(user_id),
    INDEX idx_portfolio(portfolio_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_watchlist_group (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    name VARCHAR(50) NOT NULL,
    sort_order INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_watchlist_stock (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    group_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    code VARCHAR(10) NOT NULL,
    name VARCHAR(50),
    type TINYINT COMMENT '1基金 2股票',
    sort_order INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_group_code(group_id, code),
    INDEX idx_user(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_price_alert (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    code VARCHAR(10) NOT NULL,
    name VARCHAR(50),
    type TINYINT COMMENT '1基金 2股票',
    condition_type TINYINT COMMENT '1涨到 2跌到 3涨幅超 4跌幅超',
    target_value DECIMAL(10,4),
    status TINYINT DEFAULT 1 COMMENT '1启用 2已触发 3禁用',
    triggered_at DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_sim_account (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL UNIQUE,
    balance DECIMAL(16,2) DEFAULT 1000000,
    total_asset DECIMAL(16,2) DEFAULT 1000000,
    total_profit DECIMAL(16,2) DEFAULT 0,
    profit_rate DECIMAL(8,4) DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_trade_strategy (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    name VARCHAR(50) NOT NULL,
    description VARCHAR(500),
    type TINYINT COMMENT '1均线策略 2网格策略 3定投策略 4自定义',
    config JSON COMMENT '策略参数配置',
    status TINYINT DEFAULT 0 COMMENT '0停用 1运行中',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_fund_dca_plan (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    portfolio_id BIGINT NOT NULL,
    code VARCHAR(10) NOT NULL,
    name VARCHAR(50),
    amount DECIMAL(16,2) NOT NULL COMMENT '每期定投金额',
    frequency TINYINT COMMENT '0每日 1每周 2每两周 3每月',
    execute_day INT COMMENT '执行日(周几1-7或几号1-28)',
    next_execute_date DATE,
    status TINYINT DEFAULT 1 COMMENT '0暂停 1执行中',
    total_invested DECIMAL(16,2) DEFAULT 0,
    total_count INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user(user_id),
    INDEX idx_status_next(status, next_execute_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. 社交库
CREATE DATABASE IF NOT EXISTS xianmu_social DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE xianmu_social;

CREATE TABLE IF NOT EXISTS t_post (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    images JSON,
    topic_id BIGINT,
    portfolio_id BIGINT,
    view_count INT DEFAULT 0,
    like_count INT DEFAULT 0,
    comment_count INT DEFAULT 0,
    status TINYINT DEFAULT 1 COMMENT '0删除 1正常 2审核中',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user(user_id),
    INDEX idx_topic(topic_id),
    INDEX idx_created(created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_comment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    parent_id BIGINT DEFAULT 0,
    content VARCHAR(1000) NOT NULL,
    like_count INT DEFAULT 0,
    status TINYINT DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_post(post_id),
    INDEX idx_user(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_like (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    target_id BIGINT NOT NULL,
    target_type TINYINT COMMENT '1帖子 2评论',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_target(user_id, target_id, target_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_follow (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    follow_user_id BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_follow(user_id, follow_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_topic (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL,
    description VARCHAR(500),
    icon VARCHAR(255),
    post_count INT DEFAULT 0,
    status TINYINT DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_name(name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_notification (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    from_user_id BIGINT,
    type TINYINT COMMENT '1点赞 2评论 3关注 4系统 5跟投通知',
    target_id BIGINT,
    target_type TINYINT,
    content VARCHAR(500),
    is_read TINYINT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user_read(user_id, is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_copy_trade (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    target_user_id BIGINT NOT NULL,
    portfolio_id BIGINT,
    copy_ratio DECIMAL(5,2) DEFAULT 1.00,
    max_amount DECIMAL(15,2),
    status TINYINT DEFAULT 1 COMMENT '0停止 1跟投中',
    total_profit DECIMAL(15,2) DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user(user_id),
    INDEX idx_target(target_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_leaderboard (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    type TINYINT COMMENT '1周收益榜 2月收益榜 3总收益榜 4人气榜',
    rank_num INT NOT NULL,
    score DECIMAL(15,4),
    period VARCHAR(20),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_type_period(type, period)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 5. AI库
CREATE DATABASE IF NOT EXISTS xianmu_ai DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE xianmu_ai;

CREATE TABLE IF NOT EXISTS t_ai_report (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    portfolio_id BIGINT,
    type TINYINT COMMENT '1组合诊断 2个股分析 3风险评估 4资产配置建议',
    title VARCHAR(200),
    content TEXT,
    score INT,
    model VARCHAR(50),
    tokens_used INT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user(user_id),
    INDEX idx_portfolio(portfolio_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_ai_chat_session (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    title VARCHAR(200),
    context JSON,
    msg_count INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_ai_chat_message (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    session_id BIGINT NOT NULL,
    role VARCHAR(20),
    content TEXT NOT NULL,
    tokens INT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_session(session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_ai_quota (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    total_quota INT DEFAULT 100,
    used_quota INT DEFAULT 0,
    reset_date DATE,
    UNIQUE KEY uk_user(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 6. 目标投资库
CREATE DATABASE IF NOT EXISTS xianmu_goal DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE xianmu_goal;

CREATE TABLE IF NOT EXISTS t_invest_goal (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    scene TINYINT COMMENT '1教育金 2养老金 3购房 4旅行 5自定义',
    target_amount DECIMAL(15,2) NOT NULL,
    current_amount DECIMAL(15,2) DEFAULT 0,
    deadline DATE,
    risk_level TINYINT,
    status TINYINT DEFAULT 1 COMMENT '0放弃 1进行中 2已达成',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_goal_allocation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    goal_id BIGINT NOT NULL,
    asset_type VARCHAR(20),
    ratio DECIMAL(5,2),
    fund_code VARCHAR(20),
    INDEX idx_goal(goal_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 7. 家庭协作库
CREATE DATABASE IF NOT EXISTS xianmu_family DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE xianmu_family;

CREATE TABLE IF NOT EXISTS t_family (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL,
    creator_id BIGINT NOT NULL,
    invite_code VARCHAR(20) NOT NULL,
    member_count INT DEFAULT 1,
    total_asset DECIMAL(18,2) DEFAULT 0,
    status TINYINT DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_invite(invite_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_family_member (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    family_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role TINYINT COMMENT '1管理员 2普通成员 3只读成员',
    nickname VARCHAR(50),
    joined_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_family_user(family_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_family_portfolio (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    family_id BIGINT NOT NULL,
    name VARCHAR(100),
    description VARCHAR(500),
    total_amount DECIMAL(15,2) DEFAULT 0,
    created_by BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_family(family_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_family_approval (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    family_id BIGINT NOT NULL,
    applicant_id BIGINT NOT NULL,
    type TINYINT COMMENT '1买入审批 2卖出审批 3大额操作 4加入申请',
    target_portfolio_id BIGINT,
    detail JSON,
    status TINYINT DEFAULT 0 COMMENT '0待审批 1通过 2拒绝',
    approver_id BIGINT,
    approved_at DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_family_status(family_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 8. 资讯库
CREATE DATABASE IF NOT EXISTS xianmu_news DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE xianmu_news;

CREATE TABLE IF NOT EXISTS t_news (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(200) NOT NULL,
    content TEXT,
    source VARCHAR(50),
    source_url VARCHAR(500),
    category TINYINT COMMENT '1股票 2基金 3宏观 4行业',
    tags JSON,
    publish_time DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_category(category),
    INDEX idx_publish(publish_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_flash_news (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    content VARCHAR(1000) NOT NULL,
    source VARCHAR(50),
    importance TINYINT DEFAULT 1 COMMENT '1普通 2重要 3紧急',
    publish_time DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_publish(publish_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
