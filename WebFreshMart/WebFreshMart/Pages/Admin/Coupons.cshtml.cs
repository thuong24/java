using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using System;
using System.Collections.Generic;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Text.Json;
using System.Threading.Tasks;
using Microsoft.Extensions.Logging;

namespace WebFreshMart.Pages.Admin
{
	[Authorize(Policy = "AdminOnly")]
	public class CouponsModel : PageModel
	{
		private readonly HttpClient _httpClient;
		private readonly ILogger<CouponsModel> _logger;

		public CouponsModel(IHttpClientFactory httpClientFactory, ILogger<CouponsModel> logger)
		{
			_httpClient = httpClientFactory.CreateClient();
			_httpClient.BaseAddress = new Uri("http://localhost:8080/api/v1/");
			_logger = logger;
		}

		public List<CouponDto> Coupons { get; set; }
		public int CurrentPage { get; set; }
		public int TotalPages { get; set; }

		public async Task<IActionResult> OnGetAsync(int page = 1)
		{
			var token = Request.Cookies["AuthToken"];
			var userId = Request.Cookies["UserId"];
			if (string.IsNullOrEmpty(token) || string.IsNullOrEmpty(userId))
			{
				_logger.LogWarning("No AuthToken or UserId found in cookie");
				return RedirectToPage("/Login");
			}

			_httpClient.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

			try
			{
				var response = await _httpClient.GetAsync($"coupons/n/page?page={page - 1}&size=10");
				if (response.IsSuccessStatusCode)
				{
					var content = await response.Content.ReadAsStringAsync();
					_logger.LogInformation("Fetched coupons: {Content}", content);
					var pageResponse = JsonSerializer.Deserialize<PageResponse>(content, new JsonSerializerOptions { PropertyNameCaseInsensitive = true });
					Coupons = pageResponse.Content;
					CurrentPage = pageResponse.Number + 1;
					TotalPages = pageResponse.TotalPages;
				}
				else
				{
					var errorResponse = await response.Content.ReadAsStringAsync();
					_logger.LogError("Failed to fetch coupons: {Error}", errorResponse);
					TempData["Error"] = "Không thể tải danh sách mã giảm giá.";
					Coupons = new List<CouponDto>();
				}
			}
			catch (HttpRequestException ex)
			{
				_logger.LogError(ex, "Failed to fetch coupons.");
				TempData["Error"] = "Đã xảy ra lỗi khi tải danh sách mã giảm giá.";
				Coupons = new List<CouponDto>();
			}

			return Page();
		}

		public class CouponDto
		{
			public long Id { get; set; }
			public string Code { get; set; }
			public double DiscountPercentage { get; set; }
			public double MinOrderValue { get; set; }
			public double MaxDiscountValue { get; set; }
			public DateTime ExpiresAt { get; set; }
			public int? MaxUsage { get; set; }
			public int UsedCount { get; set; }
		}

		public class PageResponse
		{
			public List<CouponDto> Content { get; set; }
			public int Number { get; set; }
			public int TotalPages { get; set; }
		}
	}
}