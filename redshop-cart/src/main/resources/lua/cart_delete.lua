-- 删除购物车中某个 SKU
-- KEYS[1] = cart:{userId}
-- ARGV[1] = skuId
-- ARGV[2] = 过期秒数
-- 返回：删除的成员数量

local key = KEYS[1]
local skuId = tostring(ARGV[1])
local expire = tonumber(ARGV[2])

local members = redis.call('ZRANGE', key, 0, -1)
local removed = 0
for i = 1, #members do
    local ok, item = pcall(cjson.decode, members[i])
    if ok and item['skuId'] ~= nil and tostring(item['skuId']) == skuId then
        removed = removed + redis.call('ZREM', key, members[i])
    end
end

if removed > 0 then
    redis.call('EXPIRE', key, expire)
end
return removed
