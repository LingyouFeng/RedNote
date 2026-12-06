package com.rednote.gateway.auth;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import cn.dev33.satoken.reactor.filter.SaReactorFilter;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * [Sa-Token 权限认证] 配置类
 *
 * @author Jason Feng
 * @since 2026-01-31 19:48
 */
@Configuration
@Slf4j
public class SaTokenConfigure {
    // 注册 Sa-Token全局过滤器
    @Bean
    public SaReactorFilter getSaReactorFilter() {
        return new SaReactorFilter()
                // 拦截全部 path
                .addInclude("/**")
                // 鉴权方法：每次访问进入
                .setAuth(obj -> {
                    log.info("==================> SaReactorFilter, Path: {}", SaHolder.getRequest().getRequestPath());
                    // 登录校验
                    SaRouter.match("/**") // 拦截所有路由
                            .notMatch("/auth/login") // 排除登录接口
                            .notMatch("/auth/verification/code/send") // 排除验证码发送接口
                            .notMatch("/note/channel/list") // 排除获取频道接口
                            .notMatch("/note/discover/note/list") // 发现页-查询笔记列表
                            .notMatch("/note/profile/note/list") // 个人主页-查询笔记列表
                            .notMatch("/note/note/detail") // 查询笔记详情
                            .notMatch("/note/note/isLikedAndCollectedData")
                            .notMatch("/comment/comment/list") // 查询评论分页数据
                            .notMatch("/comment/comment/child/list") // 查询评论分页数据
                            .notMatch("/user/user/profile") // 查询评论分页数据
                            .notMatch("/search/search/note") // 笔记搜索
                            .notMatch("/product/product/categories/top") // 商品-查询顶层分类
                            .notMatch("/product/product/categories/children/**") // 商品-查询子级分类（路径带 id）
                            .notMatch("/product/product/recommend/list") // 商品-查询商品推荐列表
                            .notMatch("/product/product/detail") // 商品-查询商品详情
                            .notMatch("/product/product/sku/spec") // 商品-查询 SKU 规格矩阵（详情页/购物车弹规格页）
                            .notMatch("/store/store/detail") // 商家-查询商家信息
                            .notMatch("/store/store/product/list") // 商家-分页查询商家商品
                            .notMatch("/inventory/api/v1/query") // 库存-查询库存状态
                            .check(r -> StpUtil.checkLogin()) // 校验是否登录
                    ;

                    // 权限认证 -- 不同模块, 校验不同权限
                    SaRouter.match("/auth/logout", r -> StpUtil.checkPermission("app:note:publish"));
                    // SaRouter.match("/auth/user/logout", r -> StpUtil.checkRole("admin"));
                    // SaRouter.match("/admin/**", r -> StpUtil.checkPermission("admin"))1;
                    // SaRouter.match("/goods/**", r -> StpUtil.checkPermission("goods"));
                    // SaRouter.match("/orders/**", r -> StpUtil.checkPermission("orders"));

                    // 更多匹配 ...  */
                })
                // 异常处理方法：每次setAuth函数出现异常时进入
                .setError(e -> {
                    // return SaResult.error(e.getMessage());
                    // 手动抛出异常，抛给全局异常处理器
                    if (e instanceof NotLoginException) {
                        throw new NotLoginException(e.getMessage(), null, null);
                    } else if (e instanceof NotPermissionException || e instanceof NotRoleException) {
                        throw new NotPermissionException(e.getMessage());
                    } else {
                        throw new RuntimeException(e.getMessage());
                    }
                })
                ;
    }
}
