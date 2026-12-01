// package com.redshop.order.fsm;
//
// import com.rednote.common.exception.BusinessException;
// import com.redshop.order.enums.OrderStatusChangeEnum;
// import com.redshop.order.enums.OrderStatusEnum;
// import jakarta.annotation.Resource;
// import lombok.extern.slf4j.Slf4j;
// import org.springframework.stereotype.Component;
// import org.squirrelframework.foundation.fsm.StateMachineBuilderFactory;
// import org.squirrelframework.foundation.fsm.UntypedStateMachineBuilder;
// import org.squirrelframework.foundation.fsm.annotation.StateMachineParameters;
// import org.squirrelframework.foundation.fsm.impl.AbstractUntypedStateMachine;
//
// /**
//  *
//  * @author Jason Feng
//  * @since 2026-11-30 20:27
//  */
// @Component
// @Slf4j
// public class OrderStateMachineFactory {
//     /**
//      * 订单状态机的Builder实例
//      * 该 Builder 实例用于创建订单状态机的实例
//      * 即通过 Squirrel 框架的状态机Builder工厂，创建出订单状态机的 Builder
//      */
//     private final UntypedStateMachineBuilder orderStateMachineBuilder;
//
//     /**
//      * 订单处理器工厂
//      * 该工厂用于创建订单处理器的实例
//      * 即通过 Squirrel 框架的状态机Builder工厂，创建出订单处理器的 Builder
//      * 订单处理器的Builder用于创建订单处理器的实例
//      * 订单处理器的实例用于处理订单状态的流转
//      * 订单处理器的实例会在订单状态机的状态流转时被调用
//      * 订单处理器的实例会根据订单状态的流转，触发订单状态的流转
//      */
//     @Resource
//     private OrderActionFactory orderActionFactory;
//
//     /**
//      * 获取订单状态机
//      *
//      * @param initState 订单初始状态
//      * @return 订单状态机实例
//      */
//     public OrderStateMachine getOrderStateMachine(OrderStatusEnum initState) {
//         OrderStateMachineFactory.OrderStateMachine orderStateMachine = this.orderStateMachineBuilder.newUntypedStateMachine(initState);
//         orderStateMachine.setOrderActionFactory(orderActionFactory);
//         return orderStateMachine;
//     }
//
//     /**
//      * 状态机的初始化其实指的是状态机Builder的初始化
//      * 即通过Squirrel框架的状态机Builder工厂，创建出订单状态机的Builder
//      * StateMachineBuilderFactory是Squirrel框架的类
//      * 该类可以基于OrderStateMachine这个自定义的订单正向状态机，来创建一个订单正向状态机的Builder-UntypedStateMachineBuilder
//      * 或者基于AfterSaleStateMachine这个自定义的订单逆向状态机，来创建一个订单逆向状态机的Builder-UntypedStateMachineBuilder
//      */
//     private OrderStateMachineFactory() {
//         /**
//          * 创建订单正向的状态机Builder实例
//          */
//         this.orderStateMachineBuilder = StateMachineBuilderFactory.create(OrderStateMachine.class);
//
//         /**
//          *  接着构造这个orderStateMachineBuilder的状态流转链条
//          *  也就是设置每次状态流转时：
//          *  会从哪个状态流转到哪个状态、流转的过程中会触发哪个事件、触发事件后由哪个action(状态机的哪个方法)来处理
//          *  遍历OrderStatusChangeEnum来对orderStateMachineBuilder进行设置
//          *  OrderStatusChangeEnum包含了订单正向状态流转的所有事件，每个事件都会触发对应的订单正向状态流转
//          *  例如：
//          *      订单创建事件：ORDER_CREATED，会触发订单状态从null状态流转到created状态
//          *      订单支付事件：ORDER_PAYED，会触发订单状态从created状态流转到payed状态
//          *      订单发货事件：ORDER_DELIVERED，会触发订单状态从payed状态流转到delivered状态
//          *      订单签收事件：ORDER_SIGNED，会触发订单状态从delivered状态流转到signed状态
//          *      订单取消事件：ORDER_CANCELED，会触发订单状态从created状态流转到canceled状态
//          *      订单拒收事件：ORDER_REFUSED，会触发订单状态从payed状态流转到refused状态
//          *      订单退款事件：ORDER_REFUNDED，会触发订单状态从delivered状态流转到refunded状态
//          *      订单完成事件：ORDER_COMPLETED，会触发订单状态从signed状态流转到completed状态
//          *      订单关闭事件：ORDER_CLOSED，会触发订单状态从canceled状态流转到closed状态
//          *      订单关闭事件：ORDER_CLOSED，会触发订单状态从refused状态流转到closed状态
//          *      订单关闭事件：ORDER_CLOSED，会触发订单状态从refunded状态流转到closed状态
//          *      订单关闭事件：ORDER_CLOSED，会触发订单状态从completed状态流转到closed状态
//          *      订单关闭事件：ORDER_CLOSED，会触发订单状态从closed状态流转到closed状态
//          *      即订单关闭事件会触发订单状态从任何状态流转到closed状态
//          */
//         for (OrderStatusChangeEnum event : OrderStatusChangeEnum.values()) {
//             /**
//              *  如果发生(fire)了ORDER_CREATED事件，会触发订单状态从null状态流转到created状态
//              *  而具体的状态流转处理，则是通过调用状态机里的onStateChange()方法来实现的
//              *  这里的fromStatus()和toStatus()都是OrderStatusChangeEnum的方法
//              *  即获取订单状态的fromStatus和toStatus
//              *  例如：
//              *      订单创建事件：ORDER_CREATED，会触发订单状态从null状态流转到created状态
//              *      订单支付事件：ORDER_PAYED，会触发订单状态从created状态流转到payed状态
//              *      订单发货事件：ORDER_DELIVERED，会触发订单状态从payed状态流转到delivered状态
//              *      订单签收事件：ORDER_SIGNED，会触发订单状态从delivered状态流转到signed状态
//              *      订单取消事件：ORDER_CANCELED，会触发订单状态从created状态流转到canceled状态
//              *      ......
//              *      订单关闭事件：ORDER_CLOSED，会触发订单状态从closed状态流转到closed状态
//              *      即订单关闭事件会触发订单状态从任何状态流转到closed状态
//              */
//             this.orderStateMachineBuilder.externalTransition().from(event.getFromStatus())
//                     .to(event.getToStatus()).on(event).callMethod("onStateChange");
//         }
//     }
//
//
//     /**
//      * 状态机的基类
//      * 自定义状态机如OrderStateMachine，需要继承自定义的基类BaseStateMachine
//      * 该自定义的基类继承自Squirrel框架提供的基类AbstractUntypedStateMachine
//      * 该自定义的基类BaseStateMachine包含了一些通用的功能和方法
//      *
//      * @param <S>
//      * @param <E>
//      */
//     public static abstract class BaseStateMachine<S, E> extends AbstractUntypedStateMachine {
//         /**
//          * 线程局部变量，用于保存异常
//          * 该变量用于保存状态机处理状态流转时抛出的异常
//          * 该变量是线程局部变量，即每个线程都有自己的副本，不会被其他线程共享
//          * 这样就可以实现我们所希望的结果：
//          * 在SpringBoot中调用了状态机的fire()方法开始处理状态流转；
//          * 接着却得到一个TransitionException异常，显然这个异常并不是我们想要得到的异常；
//          * 我们希望onStateChange方法抛出的如果是业务异常，则fire方法抛出的也是业务异常；
//          * 所以在onStateChange方法中使用ThreadLocal将异常保存起来；
//          * 此时fire方法就无法检测到实际业务代码是否抛出了异常；
//          * 此时等fire方法返回时，再判断ThreadLocal中是否有异常；
//          * 如果有异常就直接抛出，这样就可以实现我们所希望的结果；
//          * 即：
//          * 状态机处理状态流转时抛出的异常，会被状态机捕获并保存到ThreadLocal中；
//          */
//         private final ThreadLocal<Exception> exceptionThreadLocal = new ThreadLocal<>();
//
//         /**
//          * 状态机处理状态流转的核心逻辑
//          * 该方法会在状态机触发一个事件后被调用
//          * 该方法会调用onStateChangeInternal()方法，处理状态从from到to的流转
//          * 该方法会捕获onStateChangeInternal()方法抛出的异常并将异常保存到exceptionThreadLocal中
//          * 这样就可以实现我们所希望的结果：
//          * 在SpringBoot中调用了状态机的fire()方法开始处理状态流转；
//          * 接着却得到一个TransitionException异常，显然这个异常并不是我们想要得到的异常；
//          * 我们希望onStateChange方法抛出的如果是业务异常，则fire方法抛出的也是业务异常；
//          * 所以在onStateChange方法中使用ThreadLocal将异常保存起来；
//          * 此时fire方法就无法检测到实际业务代码是否抛出了异常；
//          * 此时等fire方法返回时，再判断ThreadLocal中是否有异常；
//          * 如果有异常就直接抛出，这样就可以实现我们所希望的结果；
//          *
//          * @param fromStatus 状态机的当前状态
//          * @param toState    状态机的目标状态
//          * @param event      状态机的事件
//          * @param context    状态机的上下文信息
//          * @throws Exception 状态机处理状态流转时抛出的异常
//          */
//         public void onStateChange(S fromStatus, S toState, E event, Object context) {
//             try {
//                 /*
//                    此时状态机已经触发了一个事件
//                    事件被触发后，就会调用onStateChangeInternal()方法，处理状态从from到to的流转
//                  */
//                 onStateChangeInternal(fromStatus, toState, event, context);
//             } catch (Exception e) {
//                 exceptionThreadLocal.set(e);
//             }
//         }
//
//         /**
//          * 正常情况下调用状态机的fire(event, context)方法，会触发调用状态机的onStateChange()方法
//          * 假如onStateChange()方法抛出业务异常，那么异常会被状态机接管；
//          * 也就是使用一个Squirrel内部的异常TransitionException对业务异常进行包装；
//          * 从而抛出的是一个TransitionException异常；
//          * 我们一般使用状态机的情景是：
//          * 在SpringBoot中调用了状态机的fire()方法开始处理状态流转；
//          * 接着却得到一个TransitionException异常，显然这个异常并不是我们想要得到的异常；
//          * 我们希望onStateChange方法抛出的如果是业务异常，则fire方法抛出的也是业务异常；
//          * 所以在onStateChange方法中使用ThreadLocal将异常保存起来；
//          * 此时fire方法就无法检测到实际业务代码是否抛出了异常；
//          * 此时等fire方法返回时，再判断ThreadLocal中是否有异常；
//          * 如果有异常就直接抛出，这样就可以实现我们所希望的结果；
//          *
//          * @param event   状态机的事件
//          * @param context 状态机的上下文信息
//          */
//         @Override
//         public void fire(Object event, Object context) {
//             // 通过父类的fire()方法来触发调用状态机的onStateChange方法
//             super.fire(event, context);
//             Exception exception = exceptionThreadLocal.get();
//             if (exception != null) {
//                 exceptionThreadLocal.remove();
//                 if (exception instanceof BusinessException) {
//                     throw (BusinessException) exception;
//                 } else {
//                     throw new RuntimeException(exception);
//                 }
//             }
//         }
//
//         /**
//          * 状态机处理状态流转的核心逻辑
//          * 该方法会在状态机触发一个事件后被调用
//          * 该方法会调用orderActionFactory.getAction(event)方法，获取一个action
//          * 然后通过调用action的onStateChange()方法，来执行状态流转时要处理的具体业务逻辑
//          * 即调用action的onStateChange()方法，来执行状态流转时要处理的具体业务逻辑
//          * 该方法是一个抽象方法，具体的实现由子类来实现
//          * 子类可以根据自己的业务需求来实现该方法
//          * 比如子类可以根据订单状态流转事件来获取一个action
//          * 然后通过调用action的onStateChange()方法，来执行状态流转时要处理的具体业务逻辑
//          * 即调用action的onStateChange()方法，来执行状态流转时要处理的具体业务逻辑
//          *
//          * @param fromStatus 状态机的当前状态
//          * @param toState    状态机的目标状态
//          * @param event      状态机的事件
//          * @param context    状态机的上下文信息
//          */
//         protected abstract void onStateChangeInternal(S fromStatus, S toState, E event, Object context);
//     }
//
//     /**
//      * 订单正向状态机
//      * 该自定义的订单正向状态机继承自BaseStateMachine
//      * 该自定义的订单正向状态机包含了一些通用的功能和方法
//      * 其中注解 @StateMachineParameters是Squirrel框架提供的，用来描述订单正向状态机，即对状态机进行一些基础性的定义；
//      * 比如定义状态流转中的：
//      * 1、状态类型stateType  定义一个状态机，必须先定义状态机里的状态是什么类型，比如这里的状态类型是 OrderStatusEnum
//      * 2、事件类型eventType  发生状态流转的事件时，会触发状态流转 需要定义这些事件是什么类型的，比如这里的事件类型是OrderStatusChange
//      * 3、上下文类型contextType 在处理状态流转时，需要一个上下文对象来传递数据
//      */
//     @StateMachineParameters(stateType = OrderStatusEnum.class, eventType = OrderStatusChangeEnum.class, contextType = Object.class)
//     public static class OrderStateMachine extends BaseStateMachine<OrderStatusEnum, OrderStatusChangeEnum> {
//         /**
//          * 订单正向状态在流转时，流转到不同的状态会触发不同的action
//          * OrderActionFactory就是一个可以根据订单状态流转事件获取对应action的action工厂
//          * 比如订单状态从null流转到created时，就需要OrderCreateAction来执行状态流转的处理
//          */
//         private OrderActionFactory orderActionFactory;
//
//         /**
//          * 设置订单正向状态在流转时，流转到不同的状态会触发不同的action
//          *
//          * @param orderActionFactory 订单正向状态在流转时，流转到不同的状态会触发不同的action
//          */
//         public void setOrderActionFactory(OrderActionFactory orderActionFactory) {
//             this.orderActionFactory = orderActionFactory;
//         }
//
//         /**
//          * 状态机处理状态流转的核心逻辑
//          * 该方法会在状态机触发一个事件后被调用
//          * 该方法会调用onStateChangeInternal()方法，处理状态从from到to的流转
//          * 该方法会调用orderActionFactory.getAction(event)方法，获取一个action
//          * 然后通过调用action的onStateChange()方法，来执行状态流转时要处理的具体业务逻辑
//          * 即调用action的onStateChange()方法，来执行状态流转时要处理的具体业务逻辑
//          *
//          * @param fromStatus 状态机的当前状态
//          * @param toState    状态机的目标状态
//          * @param event      状态机的事件
//          * @param context    状态机的上下文信息
//          */
//         @Override
//         public void onStateChange(OrderStatusEnum fromStatus, OrderStatusEnum toState, OrderStatusChangeEnum event, Object context) {
//             super.onStateChange(fromStatus, toState, event, context);
//         }
//
//         /**
//          * 状态机处理状态流转的核心逻辑
//          * 该方法会在状态机触发一个事件后被调用
//          * 该方法会调用orderActionFactory.getAction(event)方法，获取一个action
//          * 然后通过调用action的onStateChange()方法，来执行状态流转时要处理的具体业务逻辑
//          * 即调用action的onStateChange()方法，来执行状态流转时要处理的具体业务逻辑
//          *
//          * @param fromStatus 状态机的当前状态
//          * @param toState    状态机的目标状态
//          * @param event      状态机的事件
//          * @param context    状态机的上下文信息
//          */
//         @Override
//         public void onStateChangeInternal(OrderStatusEnum fromStatus, OrderStatusEnum toState, OrderStatusChangeEnum event, Object context) {
//             OrderStateAction<?> action = orderActionFactory.getAction(event);
//             if (action != null) {
//                 action.onStateChange(event, context);
//             }
//         }
//     }
// }
