-- 回滚库存：把占用退回可售
-- KEYS[1] = inventory:{skuId}:bucket
-- ARGV[1] = startBucket   起始桶号（1-based，与预扣时一致）
-- ARGV[2] = quantity      归还数量
-- 返回：1 成功；0 该桶未预热（不创建新 key，避免脏数据）

local bucketKey = KEYS[1] .. ":" .. ARGV[1]
local quantity = tonumber(ARGV[2])

if not quantity or quantity <= 0 then
    return redis.error_reply("ERR quantity must be positive integer")
end

-- 未预热过的 SKU 不归还，避免凭空造出一个没有 TTL 的桶
if redis.call("EXISTS", bucketKey) == 0 then
    return 0
end

redis.call("INCRBY", bucketKey, quantity)
return 1
