package study;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/book")
public class BookServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException, ServletException {
        String id = req.getParameter("id");
        if (id == null || !id.matches("[1-9][0-9]{0,5}")) {
            resp.sendError(400);
            return;
        }
        if (!id.equals("1") && !id.equals("2")) {
            resp.sendError(404);
            return;
        }
        req.setAttribute("bookId", Integer.parseInt(id));
        req.setAttribute("stock", id.equals("1") ? 2 : 0);
        req.getRequestDispatcher("/WEB-INF/pages/book.jsp").forward(req, resp);
    }
}
