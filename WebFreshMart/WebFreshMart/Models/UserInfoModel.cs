using System;
using System.IdentityModel.Tokens.Jwt;
using System.Linq;
using System.Collections.Generic;

namespace WebFreshMart.Models
{
	public class UserInfoModel
	{
		public int Id { get; set; }
		public string Email { get; set; }
		public string Username { get; set; }
		public string[] Roles { get; set; }
		public Dictionary<string, string> AllClaims { get; set; } = new();

		public static UserInfoModel FromToken(string token)
		{
			if (string.IsNullOrEmpty(token))
			{
				return null;
			}

			try
			{
				var jwtHandler = new JwtSecurityTokenHandler();
				var jwtToken = jwtHandler.ReadJwtToken(token);


				var allClaims = new Dictionary<string, string>();

				foreach (var claim in jwtToken.Claims)
				{

					if (!allClaims.ContainsKey(claim.Type))
						allClaims[claim.Type] = claim.Value;
				}

				// Lấy giá trị claim quan trọng
				var id = jwtToken.Claims.FirstOrDefault(c => c.Type == "id")?.Value;
				var email = jwtToken.Claims.FirstOrDefault(c => c.Type == "email")?.Value;
				var username = jwtToken.Claims.FirstOrDefault(c => c.Type == "sub")?.Value;
				var roles = jwtToken.Claims
									.Where(c => c.Type == "roles" || c.Type == "role")
									.Select(c => c.Value)
									.ToArray();

				var userInfo = new UserInfoModel
				{
					Id = int.TryParse(id, out var parsedId) ? parsedId : 0,
					Email = email,
					Username = username,
					Roles = roles,
					AllClaims = allClaims
				};

				return userInfo;
			}
			catch (Exception ex)
			{
				return null;
			}
		}
	}
}
