package com.lostandfound.io.lostfound.service;


import java.security.SecureRandom;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.web.multipart.MultipartFile;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailException;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;


import com.lostandfound.io.lostfound.config.Myconfig;
import com.lostandfound.io.lostfound.dto.PasswordDto;
import com.lostandfound.io.lostfound.entity.ItemClaim.ItemType;
import com.lostandfound.io.lostfound.entity.foundItem;
import com.lostandfound.io.lostfound.entity.lostItem;
import com.lostandfound.io.lostfound.entity.user;
import com.lostandfound.io.lostfound.repository.foundRepo;
import com.lostandfound.io.lostfound.repository.lostFoundRepo;
import com.lostandfound.io.lostfound.repository.lostRepo;
import com.lostandfound.io.lostfound.util.AES;
import com.lostandfound.io.lostfound.util.EmailHelper;
import com.lostandfound.io.lostfound.util.ReportPhotoStorage;
import com.lostandfound.io.lostfound.dto.ChangePasswordDto;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
@RequiredArgsConstructor
@Service
public class lostFoundService {
	private final lostRepo lostrepo;
	private final foundRepo foundrepo;
	private final lostFoundRepo lostfoundrepo;
	private final EmailHelper emailhelper;
	private final RedisService redisService;
	private final SecureRandom secureRandom;
	private final ReportNotification reportNotification;

	

	public Object getLostItem() {
		List<lostItem> lostitem=lostrepo.findAll();
		if(lostitem.isEmpty()){
			return new Object();
		}
		return lostitem;
	}

	public Object addLostItem(
	        lostItem lostitem,
	        MultipartFile image,
	        HttpSession session) {

	    user loggedUser = (user) session.getAttribute("user");

	    if (loggedUser == null) {
	        return "User is not logged in";
	    }

	    try {
            if (image != null && !image.isEmpty()) {
                lostitem.setImage(ReportPhotoStorage.store(image, Paths.get("uploads/items")));
            }
	        lostitem.setUserId(loggedUser.getId());

	        lostItem saved = lostrepo.save(lostitem);
	        reportNotification.announce(ItemType.LOST, saved.getId(), saved.getItemName());
	        return saved;

	    } catch (IllegalArgumentException e) {
            return e.getMessage();
        } catch (IOException e) {
            return "Failed to upload image";
	    }
	}
	public String delLostItem(int id, HttpSession session) {

	    user loggedUser = (user) session.getAttribute("user");

	    if (loggedUser == null) {
	        return "User is not logged in";
	    }

	    Optional<lostItem> item = lostrepo.findById(id);

	    if (item.isEmpty()) {
	        return "Item not found";
	    }

	    if (item.get().getUserId() != loggedUser.getId() && !"ADMIN".equals(loggedUser.getRole())) {
	        return "You are not authorized to delete this item";
	    }

	    lostrepo.deleteById(id);

	    return "Lost item deleted successfully";
	}

	public Object upLostItem(lostItem lostitem,int id,
	        HttpSession session) {
        return upLostItem(lostitem, id, session, null, false);
    }

    public Object upLostItem(lostItem lostitem, int id, HttpSession session,
            MultipartFile file, boolean keepCurrentImage) {

	    user loggedUser = (user) session.getAttribute("user");

	    if (loggedUser == null) {
	        return "User is not logged in";
	    }

	    Optional<lostItem> item = lostrepo.findById(id);

	    if (item.isEmpty()) {
	        return "Item not found";
	    }

	    lostItem existitem = item.get();

	    if (existitem.getUserId() != loggedUser.getId() && !"ADMIN".equals(loggedUser.getRole())) {
	        return "You are not authorized to update this item";
	    }

	    String image = keepCurrentImage ? existitem.getImage() : lostitem.getImage();
        if (file != null && !file.isEmpty()) {
            try {
                image = ReportPhotoStorage.store(file, Paths.get("uploads/items"));
            } catch (IllegalArgumentException e) {
                return e.getMessage();
            } catch (IOException e) {
                return "Failed to upload image";
            }
        }

	    existitem.setItemName(lostitem.getItemName());
	    existitem.setDateLost(lostitem.getDateLost());
	    existitem.setDescription(lostitem.getDescription());
	    existitem.setImage(image);
	    existitem.setLocation(lostitem.getLocation());
	    existitem.setStatus(lostitem.getStatus());

	    return lostrepo.save(existitem);
	}

	public Optional<lostItem> getByIdLostItem(int id) {
		return lostrepo.findById(id);
	}
	
	public List<lostItem> getMyLostItems(HttpSession session) {

	    user loggedUser = (user) session.getAttribute("user");

	    if (loggedUser == null) {
	        return List.of();
	    }

	    return lostrepo.findByUserId(loggedUser.getId());
	}
	
	//found item

	public Object getFoundItem() {
		return foundrepo.findAll();
	}

	public Object addFoundItem(
	        foundItem founditem,
	        MultipartFile image,
	        HttpSession session) {

	    user loggedUser = (user) session.getAttribute("user");

	    if (loggedUser == null) {
	        return "User is not logged in";
	    }

	    try {
            if (image != null && !image.isEmpty()) {
                founditem.setImage(ReportPhotoStorage.store(image, Paths.get("uploads/items")));
            }
	        founditem.setUserId(loggedUser.getId());

	        foundItem saved = foundrepo.save(founditem);
	        reportNotification.announce(ItemType.FOUND, saved.getId(), saved.getItemName());
	        return saved;

	    } catch (IllegalArgumentException e) {
            return e.getMessage();
        } catch (IOException e) {
            return "Failed to upload image";
	    }
	}

	public String delFoundItem(int id, HttpSession session) {

	    user loggedUser = (user) session.getAttribute("user");

	    if (loggedUser == null) {
	        return "User is not logged in";
	    }

	    Optional<foundItem> item = foundrepo.findById(id);

	    if (item.isEmpty()) {
	        return "Item not found";
	    }

	    if (item.get().getUserId() != loggedUser.getId() && !"ADMIN".equals(loggedUser.getRole())) {
	        return "You are not authorized to delete this item";
	    }

	    foundrepo.deleteById(id);

	    return "Found item deleted successfully";
	}

	public Object upFoundItem(
	        foundItem founditem,
	        int id,
	        HttpSession session) {
        return upFoundItem(founditem, id, session, null, false);
    }

    public Object upFoundItem(foundItem founditem, int id, HttpSession session,
            MultipartFile file, boolean keepCurrentImage) {

	    user loggedUser = (user) session.getAttribute("user");

	    if (loggedUser == null) {
	        return "User is not logged in";
	    }

	    Optional<foundItem> item = foundrepo.findById(id);

	    if (item.isEmpty()) {
	        return "Item not found";
	    }

	    foundItem existitem = item.get();

	    if (existitem.getUserId() != loggedUser.getId() && !"ADMIN".equals(loggedUser.getRole())) {
	        return "You are not authorized to update this item";
	    }

	    String image = keepCurrentImage ? existitem.getImage() : founditem.getImage();
        if (file != null && !file.isEmpty()) {
            try {
                image = ReportPhotoStorage.store(file, Paths.get("uploads/items"));
            } catch (IllegalArgumentException e) {
                return e.getMessage();
            } catch (IOException e) {
                return "Failed to upload image";
            }
        }

	    existitem.setItemName(founditem.getItemName());
	    existitem.setDateLost(founditem.getDateLost());
	    existitem.setDescription(founditem.getDescription());
	    existitem.setImage(image);
	    existitem.setLocation(founditem.getLocation());
	    existitem.setStatus(founditem.getStatus());

	    return foundrepo.save(existitem);
	}

	public Optional<foundItem> getByIdFoundItem(int id) {
		return foundrepo.findById(id);
		
	}
	
	public List<foundItem> getMyFoundItems(HttpSession session) {

	    user loggedUser = (user) session.getAttribute("user");

	    if (loggedUser == null) {
	        return List.of();
	    }

	    return foundrepo.findByUserId(loggedUser.getId());
	}
	
//user service
	public String addUser(user user,BindingResult result) {
		// Password match validation
				if (!user.getPassword().equals(user.getConfirmpassword())) {
					result.rejectValue("confirmPassword", "error.confirmPassword",
							"* Password and Confirm Password should be same");
				}

				// Uniqueness checks
				if (lostfoundrepo.existsByEmail(user.getEmail())) {
					result.rejectValue("email", "error.email", "* Email should be unique");
				}

				if (lostfoundrepo.existsByMobile(user.getMobile())) {
					result.rejectValue("mobile", "error.mobile", "* Mobile number should be unique");
				}

				// Validation failure
				if (result.hasErrors()) {
					return "register.html";
				}

				// OTP generation & persistence
				int otp = secureRandom.nextInt(100000, 1_000_000);

				emailhelper.sendOtp(otp, user.getName(), user.getEmail());
				redisService.saveUserDto(user.getEmail(), user);
				redisService.saveOtp(user.getEmail(), otp);

	        return "OTP sent successfully";
	}

//	public Object getUser() {
//		return lostfoundrepo.findAll();
//		}
//
//	public Object getUserById(int id) {
//		return lostfoundrepo.findById(id);
//	}
//
//	public String deleteById(int id) {
//		lostfoundrepo.deleteById(id);
//		return "user deleted successfuly";
//	}
//
//	public String upUser(int id, user user) {
//		Optional<user> ouser=lostfoundrepo.findById(id);
//		if(ouser.isPresent()) {
//			user existeduser=ouser.get();
//			existeduser.setName(user.getName());
//			existeduser.setEmail(user.getEmail());
//			existeduser.setPassword(user.getPassword());
//			existeduser.setRole(user.getRole());
//			return "data got updated";
//		}else{
//		return "data not got updated";
//		}
//	}

	public Object loginUser(user user, HttpSession session) {
	    
		Optional<user> optionalUser = lostfoundrepo.findByEmail(user.getEmail());

		// Email validation
		if (optionalUser.isEmpty()) {
			return "email is not exist";
		}

		user userOne = optionalUser.get();

		// Password validation
		String decryptedPassword = AES.decrypt(userOne.getPassword());
		if (!decryptedPassword.equals(user.getPassword())) {
			return "issue in password";
		}


		// Successful login
		session.setAttribute("user", userOne);
		

		return userOne;
	}

	public String submitOtp(int otp, String email, RedirectAttributes attributes) {
		
		user userDto = redisService.getUserDto(email);

		// User DTO expired (timeout)
		if (userDto == null) {
			attributes.addFlashAttribute("fail", "Timeout Try Again Creating a New Account");
			return "redirect:/register";
		}

		int storedOtp = redisService.getOtp(email);

		// OTP expired
		if (storedOtp == 0) {
			attributes.addFlashAttribute("fail", "OTP Expired, Resend Otp and Try Again");
			attributes.addFlashAttribute("email", email);
			return "redirect:/otp";
		}

		// OTP mismatch
		if (otp != storedOtp) {
			attributes.addFlashAttribute("fail", "Invalid OTP Try Again");
			attributes.addFlashAttribute("email", email);
			return "redirect:/otp";
		}

		// OTP success → create user
		user user = new user(null, userDto.getName(), userDto.getEmail(),
				AES.encrypt(userDto.getPassword()),AES.encrypt(userDto.getPassword()),userDto.getMobile(), "USER",userDto.getProfilePhoto(),userDto.getAddress(),userDto.getCity(),userDto.getState(),userDto.getPincode());

		lostfoundrepo.save(user);

		attributes.addFlashAttribute("pass", "Account Registered Success");
		return "redirect:/main";
	}

	public String resendOtp(String email, RedirectAttributes attributes) {
		user userDto = redisService.getUserDto(email);

		// DTO expired
		if (userDto == null) {
			attributes.addFlashAttribute("fail", "Timeout Try Again Creating a New Account");
			return "redirect:/register";
		}

		int otp = secureRandom.nextInt(100000, 1_000_000);

		emailhelper.sendOtp(otp, userDto.getName(), userDto.getEmail());
		redisService.saveOtp(userDto.getEmail(), otp);

		attributes.addFlashAttribute("pass", "Otp Re-Sent Success");
		attributes.addFlashAttribute("email", userDto.getEmail());

		return "OTP SENT SUSSUSFULY";
	}

	public ResponseEntity<String> forgotPassword(String email) {
        var account = lostfoundrepo.findByEmail(email.trim());
        if (account.isEmpty()) {
            return ResponseEntity.ok("If an account exists, a reset code will be sent.");
        }

        user accountUser = account.get();
        int otp = secureRandom.nextInt(100000, 1_000_000);
        if (!redisService.issueResetCode(accountUser.getId(), otp)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body("Wait at least one minute between requests for a new code.");
        }
        try {
            emailhelper.sendPasswordResetOtp(otp, accountUser.getEmail());
        } catch (MailException failure) {
            redisService.verifyAndConsumeResetCode(accountUser.getId(), otp);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Unable to send the reset email. Please try again in one minute.");
        }

        return ResponseEntity.ok("If an account exists, a reset code will be sent.");
    }

    public ResponseEntity<String> resetPassword(PasswordDto passwordDto) {
        if (!passwordDto.getPassword().equals(passwordDto.getConfirmPassword())) {
            return ResponseEntity.badRequest().body("Passwords do not match.");
        }

        var account = lostfoundrepo.findByEmail(passwordDto.getEmail().trim());
        if (account.isEmpty()) {
            return ResponseEntity.badRequest().body("The reset code is invalid or expired.");
        }

        user accountUser = account.get();
        String encryptedPassword = AES.encrypt(passwordDto.getPassword());
        if (encryptedPassword == null) {
            return ResponseEntity.internalServerError().body("Unable to update your password.");
        }
        long result = redisService.verifyAndConsumeResetCode(accountUser.getId(), passwordDto.getOtp());
        if (result == -1) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body("Too many incorrect codes. Request a new code.");
        }
        if (result != 1) {
            return ResponseEntity.badRequest().body("The reset code is invalid or expired.");
        }

        accountUser.setPassword(encryptedPassword);
        accountUser.setConfirmpassword(encryptedPassword);
        lostfoundrepo.saveAndFlush(accountUser);
        return ResponseEntity.ok("Your password was updated. You can now sign in.");
    }

    public Object getProfile(HttpSession session) {

	    user loggedUser = (user) session.getAttribute("user");

	    if (loggedUser == null) {
	        return "User is not logged in";
	    }

	    return lostfoundrepo.findById(loggedUser.getId());
	}
	
	public Object updateProfile(
	        user updatedUser,
	        HttpSession session) {

	    user loggedUser = (user) session.getAttribute("user");

	    if (loggedUser == null) {
	        return "User is not logged in";
	    }

	    Optional<user> optionalUser =
	            lostfoundrepo.findById(loggedUser.getId());

	    if (optionalUser.isEmpty()) {
	        return "User not found";
	    }

	    user existingUser = optionalUser.get();

	    existingUser.setName(updatedUser.getName());
	    existingUser.setMobile(updatedUser.getMobile());
	    existingUser.setProfilePhoto(updatedUser.getProfilePhoto());
	    existingUser.setAddress(updatedUser.getAddress());
	    existingUser.setCity(updatedUser.getCity());
	    existingUser.setState(updatedUser.getState());
	    existingUser.setPincode(updatedUser.getPincode());

	    user savedUser = lostfoundrepo.save(existingUser);

	    session.setAttribute("user", savedUser);

	    return savedUser;
	}
	public Object uploadProfilePhoto(
	        MultipartFile file,
	        HttpSession session) {

	    user loggedUser = (user) session.getAttribute("user");

	    if (loggedUser == null) {
	        return "User is not logged in";
	    }

	    if (file == null || file.isEmpty()) {
	        return "Please select an image";
	    }

	    try {

	        String uploadDir = Paths.get("uploads/profile")
	                .toAbsolutePath()
	                .toString();

	        System.out.println("Upload folder: " + uploadDir);

	        Path uploadPath = Paths.get(uploadDir);

	        if (!Files.exists(uploadPath)) {
	            Files.createDirectories(uploadPath);
	        }

	        String fileName = System.currentTimeMillis()
	                + "_" + file.getOriginalFilename();

	        Path filePath = uploadPath.resolve(fileName);

	        Files.write(filePath, file.getBytes());

	        String photoPath = "/uploads/profile/" + fileName;

	        loggedUser.setProfilePhoto(photoPath);

	        user savedUser = lostfoundrepo.save(loggedUser);

	        session.setAttribute("user", savedUser);

	        return savedUser;

	    } catch (IOException e) {

	        e.printStackTrace();

	        return "Failed to upload profile photo";
	    }
	}
    public Map<String, Long> getAdminStats() {
        return Map.of(
                "totalUsers", lostfoundrepo.count(),
                "totalLostItems", lostrepo.count(),
                "totalFoundItems", foundrepo.count());
    }

    public record AdminUser(Integer id, String name, String email, long mobile, String role) {}

    public List<AdminUser> getAdminUsers() {
        return lostfoundrepo.findAll().stream()
                .map(account -> new AdminUser(account.getId(), account.getName(), account.getEmail(),
                        account.getMobile(), account.getRole()))
                .toList();
    }

	public Object changePassword(
	        ChangePasswordDto passwordDto,
	        HttpSession session) {

	    user loggedUser = (user) session.getAttribute("user");

	    if (loggedUser == null) {
	        return "User is not logged in";
	    }

	    Optional<user> optionalUser =
	            lostfoundrepo.findById(loggedUser.getId());

	    if (optionalUser.isEmpty()) {
	        return "User not found";
	    }

	    user existingUser = optionalUser.get();

	    // Check current password
	    String decryptedPassword =
	            AES.decrypt(existingUser.getPassword());

	    if (decryptedPassword == null || !decryptedPassword.equals(passwordDto.getCurrentPassword())) {
	        return "Current password is incorrect";
	    }

        String newPassword = passwordDto.getNewPassword();
        if (newPassword == null || newPassword.isBlank() || newPassword.length() < 8) {
            return "Your new password must contain at least 8 characters.";
        }

	    // Check new password and confirm password
	    if (!passwordDto.getNewPassword()
	            .equals(passwordDto.getConfirmPassword())) {

	        return "New passwords do not match";
	    }

	    // Prevent using the same password
	    if (passwordDto.getCurrentPassword()
	            .equals(passwordDto.getNewPassword())) {

	        return "New password must be different";
	    }

	    // Encrypt and save new password
	    existingUser.setPassword(
	            AES.encrypt(passwordDto.getNewPassword())
	    );

	    existingUser.setConfirmpassword(
	            AES.encrypt(passwordDto.getNewPassword())
	    );

	    user savedUser = lostfoundrepo.save(existingUser);

	    // Update session
	    session.setAttribute("user", savedUser);

	    return "Password changed successfully";
	}

	
		

	

}
