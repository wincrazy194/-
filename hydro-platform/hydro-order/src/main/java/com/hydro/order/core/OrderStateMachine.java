package com.hydro.order.core;

import java.util.*;

/**
 * 订单状态机 - 定义合法的状态流转路径，防止跳状态
 * 路径: CREATED → DISPATCHED → LOADING → ON_WAY → UNLOADING → FINISHED
 */
public class OrderStateMachine {

    public static final String CREATED    = "CREATED";
    public static final String DISPATCHED = "DISPATCHED";
    public static final String LOADING    = "LOADING";
    public static final String ON_WAY     = "ON_WAY";
    public static final String UNLOADING  = "UNLOADING";
    public static final String FINISHED   = "FINISHED";
    public static final String CANCELLED  = "CANCELLED";

    /** 定义合法的后继状态映射 */
    private static final Map<String, Set<String>> TRANSITIONS = new HashMap<>();

    static {
        TRANSITIONS.put(CREATED,    new LinkedHashSet<>(Arrays.asList(DISPATCHED)));
        TRANSITIONS.put(DISPATCHED, new LinkedHashSet<>(Arrays.asList(LOADING)));
        TRANSITIONS.put(LOADING,    new LinkedHashSet<>(Arrays.asList(ON_WAY)));
        TRANSITIONS.put(ON_WAY,     new LinkedHashSet<>(Arrays.asList(UNLOADING)));
        TRANSITIONS.put(UNLOADING,  new LinkedHashSet<>(Arrays.asList(FINISHED)));
        // CANCELLED 可由 CREATED/DISPATCHED 直接转换
        Set<String> cancelTargets = new LinkedHashSet<>(Arrays.asList(CANCELLED));
        TRANSITIONS.get(CREATED).addAll(cancelTargets);
        TRANSITIONS.get(DISPATCHED).addAll(cancelTargets);
        // FINISHED 为终态，没有后继
    }

    /**
     * 校验状态转换是否合法
     * @param currentState 当前状态
     * @param targetState  目标状态
     * @throws RuntimeException 如果转换不合法
     */
    public static void validateTransition(String currentState, String targetState) {
        if (currentState == null) {
            throw new RuntimeException("订单当前状态为空，数据异常！");
        }
        Set<String> allowed = TRANSITIONS.get(currentState);
        if (allowed == null || allowed.isEmpty()) {
            throw new RuntimeException("订单已处于终态 [" + currentState + "]，不可再流转！");
        }
        if (!allowed.contains(targetState)) {
            throw new RuntimeException(
                "状态流转非法：当前 [" + currentState + "] 不允许跳转到 [" + targetState + "]，" +
                "合法路径为 → " + String.join(" / ", allowed));
        }
    }

    /**
     * 获取某状态的描述
     */
    public static String describe(String state) {
        switch (state) {
            case CREATED:    return "已创建";
            case DISPATCHED: return "已指派运力";
            case LOADING:    return "装货中";
            case ON_WAY:     return "在途运输中";
            case UNLOADING:  return "卸货中";
            case FINISHED:   return "已完结";
            case CANCELLED:  return "已取消";
            default:         return "未知(" + state + ")";
        }
    }

    /**
     * 获取某状态的下一个合法状态（用于扫码交接自动推进）
     * 使用显式映射而非 Set 迭代，避免新增状态转换时行为变化
     * @return 下一状态，如果是终态返回 null
     */
    private static final Map<String, String> NEXT_STATE_MAP = new HashMap<>();
    static {
        NEXT_STATE_MAP.put(CREATED, DISPATCHED);
        NEXT_STATE_MAP.put(DISPATCHED, LOADING);
        NEXT_STATE_MAP.put(LOADING, ON_WAY);
        NEXT_STATE_MAP.put(ON_WAY, UNLOADING);
        NEXT_STATE_MAP.put(UNLOADING, FINISHED);
    }

    public static String getNextState(String currentState) {
        return NEXT_STATE_MAP.get(currentState);
    }
}
