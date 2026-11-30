-- 删除购物车中某个 SKU
-- KEYS[1] = cart:{userId}:order
-- KEYS[2] = cart:{userId}:info
-- KEYS[3] = cart:{userId}:attr
-- KEYS[4] = cart:{userId}:qty
-- ARGV[1] = skuId
-- 返回：删除的排序成员数量（1 表示存在并已删除）

local skuId = tostring(ARGV[1])

local removed = redis.call('ZREM', KEYS[1], skuId)
redis.call('HDEL', KEYS[2], skuId)
redis.call('HDEL', KEYS[3], skuId)
redis.call('HDEL', KEYS[4], skuId)

return removed
