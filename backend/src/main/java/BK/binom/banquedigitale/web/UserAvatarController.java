package BK.binom.banquedigitale.web;

import lombok.AllArgsConstructor;
import BK.binom.banquedigitale.entity.Client;
import BK.binom.banquedigitale.entity.User;
import BK.binom.banquedigitale.repository.ClientRepository;
import BK.binom.banquedigitale.repository.UserRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Optional;

@RestController
@AllArgsConstructor
@CrossOrigin(origins = "*")
@RequestMapping("/api")
public class UserAvatarController {

    private final UserRepository userRepository;
    private final ClientRepository clientRepository;

    @PostMapping(path = "/users/{id}/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadAvatar(@PathVariable Long id, @RequestParam("file") MultipartFile file, Authentication auth) {
        // Rechercher d'abord un utilisateur correspondant à cet ID
        Optional<User> userOpt = userRepository.findById(id);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            boolean isAdmin = auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            String authenticatedEmail = auth != null ? auth.getName() : null;
            if (!isAdmin && (authenticatedEmail == null || !authenticatedEmail.equals(user.getEmail()))) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Accès interdit"));
            }
            try {
                Path uploads = Paths.get(System.getProperty("user.dir"), "uploads", "avatars");
                Files.createDirectories(uploads);
                String original = file.getOriginalFilename();
                String ext = "";
                if (original != null && original.contains(".")) ext = original.substring(original.lastIndexOf('.'));
                String filename = "user_" + id + "_" + System.currentTimeMillis() + ext;
                Path target = uploads.resolve(filename);
                Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
                user.setAvatarFilename(filename);
                userRepository.save(user);
                return ResponseEntity.ok(Map.of("avatarUrl", "/api/users/" + id + "/avatar"));
            } catch (Exception e) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", "Erreur lors du téléchargement"));
            }
        }

        // If no User found, allow admin to attach avatar directly to Client
        Optional<Client> clientOpt = clientRepository.findById(id);
        if (clientOpt.isPresent()) {
            boolean isAdmin = auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            if (!isAdmin) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Accès interdit"));
            }
            Client client = clientOpt.get();
            try {
                Path uploads = Paths.get(System.getProperty("user.dir"), "uploads", "avatars");
                Files.createDirectories(uploads);
                String original = file.getOriginalFilename();
                String ext = "";
                if (original != null && original.contains(".")) ext = original.substring(original.lastIndexOf('.'));
                String filename = "client_" + id + "_" + System.currentTimeMillis() + ext;
                Path target = uploads.resolve(filename);
                Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
                client.setAvatarFilename(filename);
                clientRepository.save(client);
                return ResponseEntity.ok(Map.of("avatarUrl", "/api/users/" + id + "/avatar"));
            } catch (Exception e) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", "Erreur lors du téléchargement"));
            }
        }

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Utilisateur ou client introuvable"));
    }

    @PostMapping(path = "/users/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadMyAvatar(@RequestParam("file") MultipartFile file, Authentication auth) {
        if (auth == null || auth.getName() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Non authentifié"));
        }
        Optional<User> userOpt = userRepository.findByEmail(auth.getName());
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Utilisateur introuvable"));
        }
        User user = userOpt.get();
        try {
            Path uploads = Paths.get(System.getProperty("user.dir"), "uploads", "avatars");
            Files.createDirectories(uploads);
            String original = file.getOriginalFilename();
            String ext = "";
            if (original != null && original.contains(".")) ext = original.substring(original.lastIndexOf('.'));
            String filename = "user_" + user.getId() + "_" + System.currentTimeMillis() + ext;
            Path target = uploads.resolve(filename);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            user.setAvatarFilename(filename);
            userRepository.save(user);
            return ResponseEntity.ok(Map.of("avatarUrl", "/api/users/me/avatar"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", "Erreur upload"));
        }
    }

    @GetMapping(path = "/users/me/avatar")
    public ResponseEntity<byte[]> getMyAvatar(Authentication auth) {
        if (auth == null || auth.getName() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        Optional<User> userOpt = userRepository.findByEmail(auth.getName());
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (user.getAvatarFilename() != null) {
                Path file = Paths.get(System.getProperty("user.dir"), "uploads", "avatars", user.getAvatarFilename());
                if (Files.exists(file)) {
                    try {
                        byte[] bytes = Files.readAllBytes(file);
                        String contentType = Files.probeContentType(file);
                        return ResponseEntity.ok().header(HttpHeaders.CONTENT_TYPE, contentType != null ? contentType : MediaType.APPLICATION_OCTET_STREAM_VALUE).body(bytes);
                    } catch (IOException e) {
                        // laisser tomber vers la valeur par défaut
                    }
                }
            }
        }

        /* SVG par défaut utilisé lorsque l'avatar est absent */
        String svg = "<svg xmlns='http://www.w3.org/2000/svg' width='128' height='128'><rect width='100%' height='100%' fill='#e9ecef'/><text x='50%' y='50%' font-size='48' text-anchor='middle' fill='#6c757d' dy='.35em'>?</text></svg>";
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_TYPE, "image/svg+xml").body(svg.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping(path = {"/users/{id}/avatar", "/clients/{id}/avatar"})
    public ResponseEntity<byte[]> getAvatar(@PathVariable Long id) {
        // Tester d'abord si l'ID correspond à un utilisateur
        Optional<User> userOpt = userRepository.findById(id);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (user.getAvatarFilename() != null) {
                Path file = Paths.get(System.getProperty("user.dir"), "uploads", "avatars", user.getAvatarFilename());
                if (Files.exists(file)) {
                    try {
                        byte[] bytes = Files.readAllBytes(file);
                        String contentType = Files.probeContentType(file);
                        return ResponseEntity.ok().header(HttpHeaders.CONTENT_TYPE, contentType != null ? contentType : MediaType.APPLICATION_OCTET_STREAM_VALUE).body(bytes);
                    } catch (IOException e) {
                        // laisser tomber vers la valeur par défaut
                    }
                }
            }
        }

        // Puis vérifier s'il s'agit d'un client
        Optional<Client> clientOpt = clientRepository.findById(id);
        if (clientOpt.isPresent()) {
            Client client = clientOpt.get();
            if (client.getAvatarFilename() != null) {
                Path file = Paths.get(System.getProperty("user.dir"), "uploads", "avatars", client.getAvatarFilename());
                if (Files.exists(file)) {
                    try {
                        byte[] bytes = Files.readAllBytes(file);
                        String contentType = Files.probeContentType(file);
                        return ResponseEntity.ok().header(HttpHeaders.CONTENT_TYPE, contentType != null ? contentType : MediaType.APPLICATION_OCTET_STREAM_VALUE).body(bytes);
                    } catch (IOException e) {
                        // laisser tomber
                    }
                }
            }
        }

        /* SVG par défaut pour image manquante */
        String svg = "<svg xmlns='http://www.w3.org/2000/svg' width='128' height='128'><rect width='100%' height='100%' fill='#e9ecef'/><text x='50%' y='50%' font-size='48' text-anchor='middle' fill='#6c757d' dy='.35em'>?</text></svg>";
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_TYPE, "image/svg+xml").body(svg.getBytes(StandardCharsets.UTF_8));
    }
}