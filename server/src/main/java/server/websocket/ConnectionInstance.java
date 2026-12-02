package server.websocket;

import java.io.IOException;
import org.eclipse.jetty.websocket.api.Session;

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

    }
}
