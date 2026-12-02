package server.websocket;

import java.io.IOException;

import com.google.gson.Gson;
import org.eclipse.jetty.websocket.api.Session;
import websocket.messages.LoadGameMessage;
import websocket.messages.ServerMessage;

public class ConnectionInstance implements Connection{

    Session session;
    public ConnectionInstance(Session session)  {
        this.session = session;
    }

    @Override
    public boolean isOpen() {
        return false;
    }

    @Override
    public void send(String message) throws IOException {
        this.session.getRemote().sendString(message);
    }
}
