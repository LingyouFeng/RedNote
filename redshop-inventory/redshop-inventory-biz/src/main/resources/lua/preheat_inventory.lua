-- KEYS[1] = inventory:{skuId}:bucket
-- ARGV[1] = totalBuckets   总桶数
-- ARGV[2] = totalAmount    总数量
-- ARGV[3] = ttlSeconds     可选，0/不传表示不过期
-- 返回：-1 = 已预热过（未做任何写入）；1 = 分配成功

local baseKey = KEYS[1]
local buckets = tonumber(ARGV[1])
local total = tonumber(ARGV[2])
local ttl = tonumber(ARGV[3] or 0)

-- 参数校验
if not buckets or buckets <= 0 or buckets % 1 ~= 0 then
    return redis.error_reply("ERR totalBuckets must be a positive integer")
end
if not total or total < 0 or total % 1 ~= 0 then
    return redis.error_reply("ERR totalAmount must be a non-negative integer")
end
if ttl and ttl < 0 then
    return redis.error_reply("ERR ttl must be >= 0")
end

local unpack = unpack or table.unpack

-- 构造所有桶 key
local keys = {}
for i = 1, buckets do
    keys[i] = baseKey .. ":" .. i
end

-- 第一遍：只读检查，任一桶已存在即视为已预热，直接返回 -1（零写入）
local existsCount = redis.call("EXISTS", unpack(keys))
if existsCount > 0 then
    return -1
end

-- 第二遍：确认未预热，执行均分写入
local base = math.floor(total / buckets)
local rem = total % buckets

for i = 1, buckets do
    local v = base + (i <= rem and 1 or 0)
    local k = keys[i]
    redis.call("SET", k, v)
    if ttl > 0 then
        redis.call("EXPIRE", k, ttl)
    end
end

return 1