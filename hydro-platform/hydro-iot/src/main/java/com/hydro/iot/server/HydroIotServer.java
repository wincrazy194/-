package com.hydro.iot.server;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import com.hydro.iot.handler.JT808MessageHandler;
import com.hydro.iot.protocol.JT808FrameDecoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

@Component
public class HydroIotServer {
    private static final Logger log = LoggerFactory.getLogger(HydroIotServer.class);
    
    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private static final int PORT = 18888;
    private static final String BIND_HOST = "127.0.0.1"; // 仅本地绑定，生产环境需配合认证中间件

    @PostConstruct
    public void start() {
        bossGroup = new NioEventLoopGroup(1);
        workerGroup = new NioEventLoopGroup();
        try {
            ServerBootstrap b = new ServerBootstrap();
            b.group(bossGroup, workerGroup)
             .channel(NioServerSocketChannel.class)
             .childHandler(new ChannelInitializer<SocketChannel>() {
                 @Override
                 public void initChannel(SocketChannel ch) throws Exception {
                     ch.pipeline().addLast(new JT808FrameDecoder());
                     ch.pipeline().addLast(new JT808MessageHandler());
                 }
             });

            ChannelFuture f = b.bind(BIND_HOST, PORT).sync();
            log.info("Hydro IoT Netty Server started on port " + PORT);
            
            // 异步监听关闭，防止阻塞Spring主线程
            new Thread(() -> {
                try {
                    f.channel().closeFuture().sync();
                } catch (InterruptedException e) {
                    log.error("Netty Server interrupted", e);
                }
            }).start();
            
        } catch (InterruptedException e) {
            log.error("Failed to start Netty Server", e);
            Thread.currentThread().interrupt();
        }
    }
    
    @PreDestroy
    public void stop() {
        if (bossGroup != null) bossGroup.shutdownGracefully();
        if (workerGroup != null) workerGroup.shutdownGracefully();
        log.info("Hydro IoT Netty Server stopped.");
    }
}
