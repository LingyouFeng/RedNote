-- KEYS[1] = inventory:{skuId}:bucket
-- ARGV[1] = startBucket    起始桶号（1-based）
-- ARGV[2] = totalBuckets   总桶数
-- ARGV[3] = quantity       扣减数量（>0 整数）

local baseKey = KEYS[1]
local startBucket = tonumber(ARGV[1])
local totalBuckets = tonumber(ARGV[2])
local quantity = tonumber(ARGV[3])

-- 参数校验
if not startBucket or startBucket < 1 or startBucket % 1 ~= 0 then
    return redis.error_reply("ERR startBucket must be positive integer")
end
if not totalBuckets or totalBuckets < 1 or totalBuckets % 1 ~= 0 then
    return redis.error_reply("ERR totalBuckets must be positive integer")
end
if startBucket > totalBuckets then
    return redis.error_reply("ERR startBucket > totalBuckets")
end
if not quantity or quantity <= 0 or quantity % 1 ~= 0 then
    return redis.error_reply("ERR quantity must be positive integer")
end

-- 生成循环遍历顺序：startBucket..totalBuckets, 1..startBucket-1
local order = {}
for i = startBucket, totalBuckets do
    order[#order + 1] = i
end
for i = 1, startBucket - 1 do
    order[#order + 1] = i
end

-- 第一遍：只读，计算扣减计划
local plan = {}
local need = quantity

for _, idx in ipairs(order) do
    local v = tonumber(redis.call("GET", baseKey .. ":" .. idx)) or 0
    if need > 0 and v > 0 then
        local d = math.min(v, need)
        plan[#plan + 1] = { idx, d }
        need = need - d
    end
    if need == 0 then
        break
    end
end

-- 一整圈都不够：零写入，返回 0
if need > 0 then
    return 0
end

-- 第二遍：确认够扣，执行写入
for _, p in ipairs(plan) do
    redis.call("DECRBY", baseKey .. ":" .. p[1], p[2])
end

return 1