using System.Security.Cryptography;
using Microsoft.AspNetCore.Authentication.Cookies;
using WebFreshMart.Models;

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddRazorPages();
builder.Services.AddHttpClient();
builder.Services.AddHttpContextAccessor();
builder.Services.AddDistributedMemoryCache();
builder.Services.AddSession(options =>
{
	options.IdleTimeout = TimeSpan.FromHours(2);
});
builder.Services.AddAuthentication(options =>
{
    options.DefaultAuthenticateScheme = CookieAuthenticationDefaults.AuthenticationScheme;
    options.DefaultSignInScheme = CookieAuthenticationDefaults.AuthenticationScheme;
    options.DefaultChallengeScheme = CookieAuthenticationDefaults.AuthenticationScheme;
})
.AddCookie(CookieAuthenticationDefaults.AuthenticationScheme, options =>
{
    options.LoginPath = "/Login";
    options.LogoutPath = "/Logout";
    options.AccessDeniedPath = "/AccessDenied";
});


// Custom Authorization
builder.Services.AddAuthorization(options =>
{
    options.AddPolicy("AdminOnly", policy =>
    {
        policy.RequireAssertion(context =>
        {
            var httpContext = context.Resource as HttpContext ??
                              (context.Resource as Microsoft.AspNetCore.Routing.RouteEndpoint)?.Metadata?
                              .GetMetadata<IHttpContextAccessor>()?.HttpContext;

            if (httpContext == null) return false;

            var token = httpContext.Request.Cookies["AuthToken"];
            var userInfo = UserInfoModel.FromToken(token);

            if (userInfo == null || userInfo.Roles == null)
                return false;

            return userInfo.Roles.Contains("ROLE_ADMIN");
        });
    });
});

var app = builder.Build();

if (!app.Environment.IsDevelopment())
{
    app.UseExceptionHandler("/Error");
    app.UseHsts();
}

app.UseSession();
app.UseHttpsRedirection();
app.UseStaticFiles();

app.UseRouting();

app.Use(async (context, next) =>
{
	var sessionId = context.Request.Cookies["sessionId"];

	if (string.IsNullOrEmpty(sessionId))
	{
		// Tạo mã random 32 bytes -> hex string
		var randomBytes = RandomNumberGenerator.GetBytes(32);
		sessionId = Convert.ToHexString(randomBytes);

		context.Response.Cookies.Append("sessionId", sessionId, new CookieOptions
		{
			HttpOnly = true,
			Secure = true, // chỉ gửi qua HTTPS
			SameSite = SameSiteMode.Strict,
			Expires = DateTimeOffset.UtcNow.AddDays(7)
		});
	}

	await next();
});

app.UseAuthentication();
app.UseAuthorization();
app.MapControllers();
app.MapRazorPages();
app.Run();
