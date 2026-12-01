package server.websocket;

import io.javalin.websocket.*;
import java.util.HashMap;
import java.util.concurrent.TimeUnit;

public class WebsocketHandler implements WsConnectHandler, WsCloseHandler, WsMessageHandler {

    public HashMap<ConnectionInstance, String> connections = new HashMap();


    public WebsocketHandler() {

    }

    @Override
    public void handleClose(WsCloseContext context) throws Exception {
        System.out.println("connection closed");
    }

    @Override
    public void handleConnect(WsConnectContext context) throws Exception {
        context.send("Connection Successful");
        context.enableAutomaticPings(30, TimeUnit.SECONDS);
    }

    @Override
    public void handleMessage(WsMessageContext context) throws Exception {
        // this is where the different parsing goes
        switch (context.message()){
            case ("CONNECT"):
                break;
            case ("MAKE_MOVE"):
                break;
            case ("LEAVE"):
                break;
            case("RESIGN"):
                break;
        }

    }


}
