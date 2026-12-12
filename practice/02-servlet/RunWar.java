import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.catalina.startup.Tomcat;

public class RunWar {
    public static void main(String[] args) throws Exception {
        var server = new Tomcat();
        var base = Files.createDirectories(Path.of("local-tomcat").toAbsolutePath());
        Files.createDirectories(base.resolve("webapps"));
        server.setBaseDir(base.toString());
        server.setPort(args.length == 0 ? 8392 : Integer.parseInt(args[0]));
        server.getConnector().setProperty("address", "127.0.0.1");
        server.addWebapp("/library", Path.of("library.war").toAbsolutePath().toString());
        server.start();
        server.getServer().await();
    }
}
