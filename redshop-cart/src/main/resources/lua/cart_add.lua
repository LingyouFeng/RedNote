-- 加入购物车（数量累加）
-- KEYS[1] = cart:{userId}:order
-- KEYS[2] = cart:{userId}:info
-- KEYS[3] = cart:{userId}:attr
-- KEYS[4] = cart:{userId}:qty
-- ARGV[1] = skuId
-- ARGV[2] = 本次增加的数量
-- ARGV[3] = 商品信息 JSON
-- ARGV[4] = 已选规格 JSON
-- ARGV[5] = 当前时间戳（毫秒），新增时作为 score
-- ARGV[6] = 过期秒数
-- ARGV[7] = 单 SKU 最大数量
-- 返回：该 SKU 的最终数量

local orderKey = KEYS[1]
local infoKey = KEYS[2]
local attrKey = KEYS[3]
local qtyKey = KEYS[4]

local skuId = tostring(ARGV[1])
local delta = tonumber(ARGV[2])
local now = tonumber(ARGV[5])
local expire = tonumber(ARGV[6])
local maxQty = tonumber(ARGV[7])

local finalQty = tonumber(redis.call('HGET', qtyKey, skuId) or '0') + delta
if finalQty > maxQty then finalQty = maxQty end
if finalQty < 1 then finalQty = 1 end

redis.call('HSET', infoKey, skuId, ARGV[3])
redis.call('HSET', attrKey, skuId, ARGV[4])
redis.call('HSET', qtyKey, skuId, finalQty)

-- 已存在则保留原 score（首次加购时间），不会因为反复加购把商品顶到最前
if redis.call('ZSCORE', orderKey, skuId) == false then
    redis.call('ZADD', orderKey, now, skuId)
end

redis.call('EXPIRE', orderKey, expire)
redis.call('EXPIRE', infoKey, expire)
redis.call('EXPIRE', attrKey, expire)
redis.call('EXPIRE', qtyKey, expire)

return finalQty
