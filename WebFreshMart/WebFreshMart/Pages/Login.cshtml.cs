using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using System;
using System.IdentityModel.Tokens.Jwt;
using System.Linq;
using System.Net.Http.Json;
using System.Text.Json;
using System.Text.Json.Serialization;
using System.Threading.Tasks;
using Microsoft.Extensions.Logging;

namespace WebFreshMart.Pages
{
	public class LoginModel : PageModel
	{
		private readonly IHttpClientFactory _httpClientFactory;
		private readonly ILogger<LoginModel> _logger;

		public LoginModel(IHttpClientFactory httpClientFactory, ILogger<LoginModel> logger)
		{
			_httpClientFactory = httpClientFactory;
			_logger = logger;
		}

		[BindProperty] public string Identifier { get; set; }
		[BindProperty] public string Password { get; set; }
		public string ErrorMessage { get; set; }

		public IActionResult OnGet(string token = null, string error = null)
		{
			if (!string.IsNullOrEmpty(error))
			{
				_logger.LogWarning("OAuth login failed with error: {Error}", error);
				TempData["Error"] = error;
				return Page();
			}

			if (!string.IsNullOrEmpty(token))
			{
				_logger.LogInformation("Received OAuth token: {Token}", token);

				try
				{
					var jwtHandler = new JwtSecurityTokenHandler();
					var jwtToken = jwtHandler.ReadJwtToken(token);

					// Log claims
					var claims = jwtToken.Claims.Select(c => $"{c.Type}: {c.Value}").ToList();
					_logger.LogInformation("JWT claims: {Claims}", string.Join(", ", claims));

					// Lưu token vào cookie
					Response.Cookies.Append("AuthToken", token, new CookieOptions
					{
						HttpOnly = true,
						Secure = true,
						SameSite = SameSiteMode.Strict,
						Expires = jwtToken.ValidTo
					});
					_logger.LogInformation("AuthToken cookie set with expiration: {Expiration}", jwtToken.ValidTo);

					// Lưu UserId vào cookie
					var userId = jwtToken.Claims.FirstOrDefault(c => c.Type == "id")?.Value;
					if (userId != null)
					{
						Response.Cookies.Append("UserId", userId, new CookieOptions
						{
							HttpOnly = true,
							Secure = true,
							SameSite = SameSiteMode.Strict,
							Expires = jwtToken.ValidTo
						});
						_logger.LogInformation("UserId cookie set: {UserId}", userId);
					}
					else
					{
						_logger.LogWarning("No 'id' claim found in token");
					}					

					TempData["Message"] = "Đăng nhập OAuth thành công!";
					return RedirectToPage("/Index");
				}
				catch (Exception ex)
				{
					_logger.LogError(ex, "Failed to process OAuth token");
					TempData["Error"] = "Lỗi khi xử lý đăng nhập OAuth.";
					return Page();
				}
			}

			return Page();
		}

		public async Task<IActionResult> OnPostAsync()
		{
			var httpClient = _httpClientFactory.CreateClient();
			httpClient.BaseAddress = new Uri("http://localhost:8080"); // Sửa BaseAddress

			var loginRequest = new LoginRequest
			{
				Identifier = Identifier,
				Password = Password
			};

			try
			{
				_logger.LogInformation("Sending login request for identifier: {Identifier}", Identifier);
				var response = await httpClient.PostAsJsonAsync("/api/v1/auth/login", loginRequest);

				if (response.IsSuccessStatusCode)
				{
					var tokenResult = await response.Content.ReadFromJsonAsync<TokenResponse>();
					_logger.LogInformation("Received JWT token: {Token}", tokenResult.Token);

					var jwtHandler = new JwtSecurityTokenHandler();
					var jwtToken = jwtHandler.ReadJwtToken(tokenResult.Token);

					// Log claims
					var claims = jwtToken.Claims.Select(c => $"{c.Type}: {c.Value}").ToList();
					_logger.LogInformation("JWT claims: {Claims}", string.Join(", ", claims));

					// Lưu token và UserId vào cookie
					Response.Cookies.Append("AuthToken", tokenResult.Token, new CookieOptions
					{
						HttpOnly = true,
						Secure = true,
						Expires = DateTimeOffset.UtcNow.AddMilliseconds(tokenResult.ExpiresIn),
						SameSite = SameSiteMode.Strict
					});
					_logger.LogInformation("AuthToken cookie set with expiration: {Expiration}", DateTimeOffset.UtcNow.AddMilliseconds(tokenResult.ExpiresIn));

					var userId = jwtToken.Claims.FirstOrDefault(c => c.Type == "id")?.Value;
					if (userId != null)
					{
						Response.Cookies.Append("UserId", userId, new CookieOptions
						{
							HttpOnly = true,
							Secure = true,
							Expires = DateTimeOffset.UtcNow.AddMilliseconds(tokenResult.ExpiresIn),
							SameSite = SameSiteMode.Strict
						});
						_logger.LogInformation("UserId cookie set: {UserId}", userId);
					}
					else
					{
						_logger.LogWarning("No 'id' claim found in token");
					}

					TempData["Message"] = "Đăng nhập thành công!";
					return RedirectToPage("/Index");
				}

				var errorResponse = await response.Content.ReadAsStringAsync();
				_logger.LogWarning("Login failed: {Error}", errorResponse);
				ErrorMessage = errorResponse.Contains("Tên người dùng hoặc mật khẩu không hợp lệ")
					? "Thông tin đăng nhập không đúng."
					: "Đã xảy ra lỗi khi đăng nhập.";
				return Page();
			}
			catch (Exception ex)
			{
				_logger.LogError(ex, "Failed to process login request");
				ErrorMessage = "Đã xảy ra lỗi khi đăng nhập. Vui lòng thử lại.";
				return Page();
			}
		}

		public class LoginRequest
		{
			[JsonPropertyName("identifier")]
			public string Identifier { get; set; }
			[JsonPropertyName("password")]
			public string Password { get; set; }
		}

		public class TokenResponse
		{
			[JsonPropertyName("token")]
			public string Token { get; set; }
			[JsonPropertyName("expiresIn")]
			public long ExpiresIn { get; set; }
		}
	}
}