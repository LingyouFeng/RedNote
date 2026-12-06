-- dedup_acquire.lua
-- 作用：防止重复提交
-- KEYS[1] 去重键，如 dedup:order:{123456}
-- ARGV[1] 过期时间（秒），需 >= 接口最大处理时长
-- ARGV[2] 请求唯一标识（UUID），用于后续安全释放和排查
-- 返回：1 = 首次请求（放行）；0 = 重复提交（拦截）
local ok = redis.call('SET', KEYS[1], ARGV[2], 'NX', 'EX', ARGV[1])
if ok then
    return 1
end
return 0