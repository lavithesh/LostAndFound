package com.lostandfound.io.lostfound.controller;

import java.util.function.Supplier;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.mail.MailException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.multipart.MultipartFile;

import com.lostandfound.io.lostfound.dto.PasswordDto;
import com.lostandfound.io.lostfound.entity.foundItem;
import com.lostandfound.io.lostfound.entity.lostItem;
import com.lostandfound.io.lostfound.entity.user;
import com.lostandfound.io.lostfound.service.lostFoundService;
import com.lostandfound.io.lostfound.dto.ChangePasswordDto;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
@RestController
public class lostFoundController {
	private lostFoundService service;

    @ExceptionHandler(MailException.class)
    public ResponseEntity<String> emailUnavailable() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body("The verification email could not be sent. Please try again later.");
    }

    private ResponseEntity<?> reportResponse(Object result) {
        if (!(result instanceof String message)) {
            return ResponseEntity.ok(result);
        }
        HttpStatus status = switch (message) {
            case "User is not logged in" -> HttpStatus.UNAUTHORIZED;
            case "You are not authorized to update this item" -> HttpStatus.FORBIDDEN;
            case "Item not found" -> HttpStatus.NOT_FOUND;
            case "Failed to upload image", "Failed to upload profile photo" -> HttpStatus.INTERNAL_SERVER_ERROR;
            default -> HttpStatus.BAD_REQUEST;
        };
        return ResponseEntity.status(status).body(message);
    }

	
	public lostFoundController(lostFoundService service) {
		this.service=service;
	}
	
	@PostMapping("/otp")
	public ResponseEntity<String> submitOtp(@RequestParam int otp, @RequestParam @NotBlank @Email String email) {
		return service.submitOtp(otp, email);
	}
	
	@GetMapping({"/", "/lostItem"})
	public Object getLostItem() {
		return service.getLostItem();
	}
	@PostMapping("/lostItem")
	public ResponseEntity<?> addLostItem(
	        @ModelAttribute lostItem lostitem,
	        @RequestParam(value = "imageFile", required = false) MultipartFile image,
	        HttpSession session) {

	    Object result = service.addLostItem(lostitem, image, session);

	    return reportResponse(result);
    }

	@DeleteMapping("/lostItem/{id}")
	public ResponseEntity<?> delLostItem(
	        @PathVariable int id,
	        HttpSession session) {

	    String result = service.delLostItem(id, session);

	    if (result.equals("User is not logged in")) {
	        return ResponseEntity
	                .status(HttpStatus.UNAUTHORIZED)
	                .body(result);
	    }

	    if (result.equals("You are not authorized to delete this item")) {
	        return ResponseEntity
	                .status(HttpStatus.FORBIDDEN)
	                .body(result);
	    }

	    if (result.equals("Item not found")) {
	        return ResponseEntity
	                .status(HttpStatus.NOT_FOUND)
	                .body(result);
	    }

	    return ResponseEntity.ok(result);
	}
	
	@PutMapping(value = "/lostItem/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<?> upLostItem(
	        @RequestBody lostItem lostitem,
	        @PathVariable int id,
	        HttpSession session) {

	    Object result = service.upLostItem(lostitem, id, session);

	    return reportResponse(result);
    }

    @PutMapping(value = "/lostItem/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> updateLostReport(
            @ModelAttribute lostItem report, @PathVariable int id,
            @RequestParam(value = "imageFile", required = false) MultipartFile file,
            @RequestParam(defaultValue = "false") boolean removeImage, HttpSession session) {
        report.setImage(null);
        return reportResponse(service.upLostItem(report, id, session, file, !removeImage));
    }

	@GetMapping("/lostItem/{id}")
	public ResponseEntity<lostItem> getByIdLostItem(@PathVariable int id) {
		return ResponseEntity.of(service.getByIdLostItem(id));
	}
	
	@GetMapping("/my-lost-items")
	public ResponseEntity<?> getMyLostItems(HttpSession session) {

	    user loggedUser = (user) session.getAttribute("user");

	    if (loggedUser == null) {
	        return ResponseEntity
	                .status(HttpStatus.UNAUTHORIZED)
	                .body("User is not logged in");
	    }

	    return ResponseEntity.ok(
	            service.getMyLostItems(session)
	    );
	}
	
	
	/* found item
	 */
	@GetMapping("/foundItem")
	public Object getFoundItem() {
		return service.getFoundItem();
	}
	@PostMapping("/foundItem")
	public ResponseEntity<?> addFoundItem(
	        @ModelAttribute foundItem founditem,
	        @RequestParam(value = "imageFile", required = false) MultipartFile image,
	        HttpSession session) {

	    Object result = service.addFoundItem(founditem, image, session);

	    return reportResponse(result);
    }

	@DeleteMapping("/foundItem/{id}")
	public ResponseEntity<?> delFoundItem(
	        @PathVariable int id,
	        HttpSession session) {

	    String result = service.delFoundItem(id, session);

	    if (result.equals("User is not logged in")) {
	        return ResponseEntity
	                .status(HttpStatus.UNAUTHORIZED)
	                .body(result);
	    }

	    if (result.equals("You are not authorized to delete this item")) {
	        return ResponseEntity
	                .status(HttpStatus.FORBIDDEN)
	                .body(result);
	    }

	    if (result.equals("Item not found")) {
	        return ResponseEntity
	                .status(HttpStatus.NOT_FOUND)
	                .body(result);
	    }

	    return ResponseEntity.ok(result);
	}
	@PutMapping(value = "/foundItem/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<?> upFoundItem(
	        @RequestBody foundItem founditem,
	        @PathVariable int id,
	        HttpSession session) {

	    Object result = service.upFoundItem(founditem, id, session);

	    return reportResponse(result);
    }

    @PutMapping(value = "/foundItem/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> updateFoundReport(
            @ModelAttribute foundItem report, @PathVariable int id,
            @RequestParam(value = "imageFile", required = false) MultipartFile file,
            @RequestParam(defaultValue = "false") boolean removeImage, HttpSession session) {
        report.setImage(null);
        return reportResponse(service.upFoundItem(report, id, session, file, !removeImage));
    }

	@GetMapping("/foundItem/{id}")
	public ResponseEntity<foundItem> getByIdFoundItem(@PathVariable int id) {
		return ResponseEntity.of(service.getByIdFoundItem(id));
	}
	
	@GetMapping("/my-found-items")
	public ResponseEntity<?> getMyFoundItems(HttpSession session) {

	    user loggedUser = (user) session.getAttribute("user");

	    if (loggedUser == null) {
	        return ResponseEntity
	                .status(HttpStatus.UNAUTHORIZED)
	                .body("User is not logged in");
	    }

	    return ResponseEntity.ok(
	            service.getMyFoundItems(session)
	    );
	}
	//user
	
	@PostMapping("/login")
    public ResponseEntity<?> loginUser(@RequestBody user user, HttpServletRequest request) {
        Object result = service.loginUser(user, request.getSession());
        if (result instanceof String) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).cacheControl(CacheControl.noStore()).body(result);
        }
        request.changeSessionId();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(result);
    }

    @GetMapping("/admin/dashboard/stats")
    public ResponseEntity<?> getAdminStats(HttpSession session) {
        return adminResponse(session, service::getAdminStats);
    }

    @GetMapping("/admin/users")
    public ResponseEntity<?> getAdminUsers(HttpSession session) {
        return adminResponse(session, service::getAdminUsers);
    }

    private ResponseEntity<?> adminResponse(HttpSession session, Supplier<?> response) {
        user account = (user) session.getAttribute("user");
        if (account == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Sign in to continue.");
        }
        if (!"ADMIN".equals(account.getRole())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Administrator access is required.");
        }
        return ResponseEntity.ok(response.get());
    }

	@GetMapping("/session")
    public ResponseEntity<?> getSessionUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        user loggedUser = session == null ? null : (user) session.getAttribute("user");
        if (loggedUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).cacheControl(CacheControl.noStore())
                    .body("User is not logged in");
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(loggedUser);
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body("Logged out successfully");
    }

	@PostMapping("/register")
	public ResponseEntity<String> addUser(@Valid @RequestBody Registration registration, BindingResult result) {
        if (result.hasErrors()) return ResponseEntity.badRequest().body("Enter a valid name, email, mobile number, and password of at least 8 characters.");
        return service.addUser(registration.name(), registration.email(), registration.mobile(),
                registration.password(), registration.confirmpassword());
	}
	
    public record Registration(@NotBlank @Size(max = 255) String name,
            @NotBlank @Email @Size(max = 255) String email, @Positive long mobile,
            @NotBlank @Size(min = 8, max = 128) String password,
            @NotBlank @Size(max = 128) String confirmpassword) {}

	@GetMapping("/resend-otp/{email}")
	public ResponseEntity<String> resendOtp(@PathVariable @Email String email) {
		return service.resendOtp(email);
	}
	
	@PostMapping("/forgot-password")
    public ResponseEntity<String> forgotPassword(
            @RequestParam @NotBlank(message = "Enter your email address.")
            @Email(message = "Enter a valid email address.") String email) {
        return service.forgotPassword(email);
    }

    @PostMapping(value = "/reset-password", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<String> resetPassword(@Valid @ModelAttribute PasswordDto passwordDto,
            BindingResult result) {
        if (result.hasFieldErrors("otp")) {
            return ResponseEntity.badRequest().body("Enter the six-digit code.");
        }
        if (result.hasErrors()) {
            return ResponseEntity.badRequest().body(result.getAllErrors().get(0).getDefaultMessage());
        }
        return service.resetPassword(passwordDto);
    }

    @GetMapping("/profile")
	public ResponseEntity<?> getProfile(HttpSession session) {

	    Object result = service.getProfile(session);

	    if (result instanceof String &&
	            result.equals("User is not logged in")) {

	        return ResponseEntity
	                .status(HttpStatus.UNAUTHORIZED)
	                .body(result);
	    }

	    return ResponseEntity.ok(result);
	}
	@PutMapping("/profile")
	public ResponseEntity<?> updateProfile(
	        @RequestBody user updatedUser,
	        HttpSession session) {

	    Object result = service.updateProfile(updatedUser, session);

	    if (result instanceof String) {

	        String message = (String) result;

	        if (message.equals("User is not logged in")) {
	            return ResponseEntity
	                    .status(HttpStatus.UNAUTHORIZED)
	                    .body(message);
	        }

	        if (message.equals("User not found")) {
	            return ResponseEntity
	                    .status(HttpStatus.NOT_FOUND)
	                    .body(message);
	        }
	    }

	    return ResponseEntity.ok(result);
	}
	
	@PostMapping("/profile/photo")
	public ResponseEntity<?> uploadProfilePhoto(
	        @RequestParam("file") MultipartFile file,
	        HttpSession session) {

	    return reportResponse(service.uploadProfilePhoto(file, session));
	}
	@PutMapping("/change-password")
	public ResponseEntity<?> changePassword(
	        @RequestBody ChangePasswordDto passwordDto,
	        HttpSession session) {

	    Object result = service.changePassword(passwordDto, session);

	    if (result instanceof String) {

	        String message = (String) result;

	        if (message.equals("User is not logged in")) {
	            return ResponseEntity
	                    .status(HttpStatus.UNAUTHORIZED)
	                    .body(message);
	        }

	        if (message.equals("User not found")) {
	            return ResponseEntity
	                    .status(HttpStatus.NOT_FOUND)
	                    .body(message);
	        }

	        if (message.equals("Current password is incorrect")) {
	            return ResponseEntity
	                    .status(HttpStatus.BAD_REQUEST)
	                    .body(message);
	        }

	        if (message.equals("New passwords do not match")
                || message.equals("Your new password must contain at least 8 characters.")) {
	            return ResponseEntity
	                    .status(HttpStatus.BAD_REQUEST)
	                    .body(message);
	        }

	        if (message.equals("New password must be different")) {
	            return ResponseEntity
	                    .status(HttpStatus.BAD_REQUEST)
	                    .body(message);
	        }
	    }

	    return ResponseEntity.ok(result);
	}
//	@GetMapping("/users")
//	public Object getUsers() {
//		return service.getUser();
//	}
//	
//	@GetMapping("/user/{id}")
//	public Object getUserById(@PathVariable int id) {
//		return service.getUserById(id);
//	}
//	
//	@DeleteMapping("/user/{id}")
//	public String delectById(@PathVariable int id) {
//		return service.deleteById(id);
//	}
//	
//	@PutMapping("/user/{id}")
//	public String upUser(@PathVariable int id,@RequestBody user user) {
//		return service.upUser(id,user);
//	}
	 
	
	
		

}
