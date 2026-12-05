package cn.wowspeeder.sw;

import io.netty.channel.WriteBufferWaterMark;
import io.netty.handler.codec.socksx.v5.Socks5CommandRequest;
import io.netty.util.AttributeKey;

import java.net.InetSocketAddress;

public class SWCommon {

    public static final AttributeKey<InetSocketAddress> REMOTE_DES = AttributeKey.valueOf("ssremotedes");
    public static final AttributeKey<Socks5CommandRequest> REMOTE_DES_SOCKS5 = AttributeKey.valueOf("socks5remotedes");
    public static final AttributeKey<String>  PASSWORD = AttributeKey.valueOf("password");

    /**
     * 代理链路的空闲兜底超时（秒），在四处 IdleStateHandler 上以 allIdle 形式生效：
     * {@link cn.wowspeeder.SWServer}、{@link cn.wowspeeder.SWLocal}、
     * {@link SWServerTcpProxyHandler}、{@link SWLocalTcpProxyHandler}。
     * 即「既不读也不写」达到该时长才关，单方向有流量不算空闲。
     *
     * <p><b>为什么是 330 而不是 300。</b> 这个值要和浏览器的空闲 socket 上限对齐：
     * Chromium 的 {@code g_used_idle_socket_timeout_s = 300}
     * （net/socket/client_socket_pool.cc），而它的池是<b>惰性清理</b>——只有下一次取 socket 时
     * 才回收超时连接，实际可能活过 300 秒一点。本端的 IdleStateHandler 却是 event loop 上的
     * 精确计时，两边都取 300 会在边界上抢跑，出现「浏览器刚决定复用、本端同时把它关掉」的偶发失败。
     * 留 30 秒余量，让本端始终晚于浏览器一步回收。
     *
     * <p><b>为什么不是 120。</b> 120 秒早于浏览器的 300 秒，等于在浏览器仍打算复用时就强行拆链，
     * 每次复用都要重新走 TCP + TLS + WebSocket 握手。tcpdump 统计 FIN 方向的实测结论是：
     * 关闭绝大多数由本端发起，其中约四成是「孤立关闭」（单条连接空闲到期），这部分正是本端
     * 可以避免的损失；成串出现的关闭则是浏览器页面级操作触发的级联，调这个值救不回来。
     *
     * <p>注：只影响「本端主动回收」，源站先发 FIN 的情形与本值无关——那由服务端 target 侧的
     * channelInactive 级联关闭，调多大都一样。
     */
    public static final int TCP_PROXY_IDEL_TIME = 330;

    /**
     * 写缓冲高低水位线，配合 {@link BackPressure} 做端到端背压。
     *
     * @deprecated 已挪到 {@link SocketOptions#WRITE_BUFFER_WATER_MARK}，
     *             和 socket 缓冲区选项放在一起更便于对照。保留此常量仅为兼容旧引用。
     */
    @Deprecated
    public static final WriteBufferWaterMark WRITE_BUFFER_WATER_MARK =
            SocketOptions.WRITE_BUFFER_WATER_MARK;
}
