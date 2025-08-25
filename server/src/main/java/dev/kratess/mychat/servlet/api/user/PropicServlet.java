package dev.kratess.mychat.servlet.api.user;

import dev.kratess.mychat.dao.UserDao;
import dev.kratess.mychat.dao.UserDaoJdbcImpl;
import dev.kratess.mychat.dto.response.UserResponseDto;
import dev.kratess.mychat.entity.User;
import dev.kratess.mychat.util.ResponseUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;

@WebServlet("/api/user/propic")
@MultipartConfig
public class PropicServlet extends HttpServlet {

    private UserDao userDao;

    @Override
    public void init() {
        // Initialize service
        this.userDao = new UserDaoJdbcImpl();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        // Check filter attributes
        User user = (User) req.getAttribute("user");
        if (user == null) {
            ResponseUtil.unexpectedError(res);
            return;
        }

        // Path to 'static' folder
        String appPath = req.getServletContext().getRealPath("");
        String uploadPath = appPath + File.separator + "static";

        // Create 'static' folder if it doesn't exist
        File uploadDir = new File(uploadPath);
        if (!uploadDir.exists()) uploadDir.mkdir();

        // Logic
        for (Part part : req.getParts()) {
            // Only process 'file' parts (avoid form fields)
            if (part.getSubmittedFileName() != null) {
                // Validate MIME type
                String mimeType = part.getContentType();
                if (!mimeType.startsWith("image/")) {
                    ResponseUtil.error(
                            res,
                            HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE,
                            "Only image files are allowed"
                    );
                    return;
                }

                // Delete old file if exists
                UUID oldPropic = user.getPropic();
                if (oldPropic != null) {
                    File oldFile = new File(uploadPath, oldPropic.toString() + ".png");
                    if (oldFile.exists()) {
                        if (!oldFile.delete()) {
                            // Log failure, but continue
                            System.err.println("Failed to delete old profile picture: " + oldFile.getAbsolutePath());
                        }
                    }
                }

                // Generate UUID file name
                UUID propicUUID = UUID.randomUUID();
                String uuidFileName = propicUUID.toString() + ".png";
                File outputFile = new File(uploadPath, uuidFileName);

                // Convert image to PNG
                try (InputStream inputStream = part.getInputStream()) {
                    BufferedImage image = ImageIO.read(inputStream);
                    if (image == null) {
                        ResponseUtil.error(res, HttpServletResponse.SC_BAD_REQUEST, "Invalid image file");
                        return;
                    }
                    ImageIO.write(image, "png", outputFile);
                }

                user.setPropic(propicUUID);
                boolean ok = userDao.updatePropic(user);
                if (ok) {
                    UserResponseDto responseDto = new UserResponseDto(user);
                    ResponseUtil.success(res, HttpServletResponse.SC_OK, responseDto);
                } else {
                    ResponseUtil.unexpectedError(res);
                }
            }
        }

        ResponseUtil.error(res, HttpServletResponse.SC_BAD_REQUEST, "No file part found");
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse res)
            throws IOException {
        // Check filter attributes
        User user = (User) req.getAttribute("user");
        if (user == null) {
            ResponseUtil.unexpectedError(res);
            return;
        }

        // Logic
        UUID propicUUID = user.getPropic();
        if (propicUUID == null) {
            ResponseUtil.error(res, HttpServletResponse.SC_BAD_REQUEST, "No profile picture to delete");
            return;
        }

        String appPath = req.getServletContext().getRealPath("");
        String uploadPath = appPath + File.separator + "static";
        File propicFile = new File(uploadPath, propicUUID.toString() + ".png");

        if (propicFile.exists()) {
            if (!propicFile.delete()) {
                ResponseUtil.error(
                        res,
                        HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        "Failed to delete profile picture file"
                );
                return;
            }
        }

        // Update user propic to null in DB
        user.setPropic(null);
        boolean ok = userDao.updatePropic(user);
        if (ok) {
            UserResponseDto responseDto = new UserResponseDto(user);
            ResponseUtil.success(res, HttpServletResponse.SC_OK, responseDto);
        } else {
            ResponseUtil.unexpectedError(res);
        }
    }

}