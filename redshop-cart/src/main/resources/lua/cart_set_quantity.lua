-- 修改购物车中某个 SKU 的数量（覆盖为指定值）
-- KEYS[1] = cart:{userId}:qty
-- ARGV[1] = skuId
-- ARGV[2] = 新的数量
-- ARGV[3] = 过期秒数
-- 返回：1 成功，0 购物车中不存在该 SKU

local qtyKey = KEYS[1]
local skuId = tostring(ARGV[1])

if redis.call('HEXISTS', qtyKey, skuId) == 0 then
    return 0
end

redis.call('HSET', qtyKey, skuId, tonumber(ARGV[2]))
redis.call('EXPIRE', qtyKey, tonumber(ARGV[3]))
return 1
