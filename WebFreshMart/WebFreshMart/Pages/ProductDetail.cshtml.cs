using System.Text.Json;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using Microsoft.AspNetCore.Mvc.Rendering;
using System.Net.Http;
using System.Net.Http.Headers;

namespace WebFreshMart.Pages
{
	public class ProductDetailModel : PageModel
	{
		private readonly HttpClient _httpClient;
		private readonly ILogger<ProductDetailModel> _logger;

		public ProductDetailModel(IHttpClientFactory httpClientFactory, ILogger<ProductDetailModel> logger)
		{
			_httpClient = httpClientFactory.CreateClient();
			_httpClient.BaseAddress = new Uri("http://localhost:8080/api/v1/"); // API backend
			_logger = logger;
		}

		[BindProperty]
		public ProductDto Product { get; set; } = new ProductDto();

		public List<CategoryDto> Categories { get; set; } = new();
		public Dictionary<long, List<CategoryDto>> CategoryTree { get; set; } = new();
		public List<ManufacturerDto> Manufacturers { get; set; } = new();
		public List<TagDto> Tags { get; set; } = new List<TagDto>();

		public async Task<IActionResult> OnGetAsync(int id)
		{

			try
			{
				// Lấy danh sách danh mục
				var categoryResponse = await _httpClient.GetAsync("categories/n");
				categoryResponse.EnsureSuccessStatusCode();
				var categoryContent = await categoryResponse.Content.ReadAsStringAsync();
				Categories = JsonSerializer.Deserialize<List<CategoryDto>>(
					categoryContent,
					new JsonSerializerOptions { PropertyNameCaseInsensitive = true }
				) ?? new List<CategoryDto>();

				// Xây dựng cây danh mục
				CategoryTree = new Dictionary<long, List<CategoryDto>>();
				foreach (var category in Categories)
				{
					var key = category.ParentId ?? 0;
					if (!CategoryTree.ContainsKey(key))
					{
						CategoryTree[key] = new List<CategoryDto>();
					}
					CategoryTree[key].Add(category);
				}

				// Lấy danh sách tag
				var tagResponse = await _httpClient.GetAsync("tags/n");
				tagResponse.EnsureSuccessStatusCode();
				var tagContent = await tagResponse.Content.ReadAsStringAsync();
				Tags = JsonSerializer.Deserialize<List<TagDto>>(tagContent, new JsonSerializerOptions { PropertyNameCaseInsensitive = true }) ?? new List<TagDto>();

				// Lấy danh sách nhà sản xuất
				var manufacturerResponse = await _httpClient.GetAsync("manufacturers/n");
				manufacturerResponse.EnsureSuccessStatusCode();
				var manufacturerContent = await manufacturerResponse.Content.ReadAsStringAsync();
				Manufacturers = JsonSerializer.Deserialize<List<ManufacturerDto>>(manufacturerContent, new JsonSerializerOptions { PropertyNameCaseInsensitive = true }) ?? new List<ManufacturerDto>();

				// Lấy chi tiết sản phẩm
				var response = await _httpClient.GetAsync($"products/n/{id}");
				response.EnsureSuccessStatusCode();

				var content = await response.Content.ReadAsStringAsync();
				Product = JsonSerializer.Deserialize<ProductDto>(content, new JsonSerializerOptions { PropertyNameCaseInsensitive = true }) ?? new ProductDto();

				return Page();
			}
			catch (HttpRequestException ex)
			{
				_logger.LogError(ex, "Lỗi khi lấy chi tiết sản phẩm cho ID {Id}", id);
				return RedirectToPage("/Error", new { message = "Không thể tải chi tiết sản phẩm. Vui lòng thử lại." });
			}
			catch (JsonException ex)
			{
				_logger.LogError(ex, "Lỗi khi deserialize chi tiết sản phẩm cho ID {Id}", id);
				return RedirectToPage("/Error", new { message = "Dữ liệu sản phẩm không hợp lệ." });
			}
			catch (Exception ex)
			{
				_logger.LogError(ex, "Lỗi bất ngờ khi lấy chi tiết sản phẩm cho ID {Id}", id);
				return RedirectToPage("/Error", new { message = "Đã xảy ra lỗi bất ngờ." });
			}
		}

		public class ProductDto
		{
			public int? ProductId { get; set; }
			public string Name { get; set; }
			public int? CategoryId { get; set; }
			public int? ManufacturerId { get; set; }
			public decimal Price { get; set; }
			public decimal SalePrice { get; set; }
			public decimal? Weight { get; set; }
			public bool IsOrganic { get; set; }
			public string Certification { get; set; }
			public string Description { get; set; }
			public int? StockQuantity { get; set; }
			public double? Rating { get; set; }
			public int? ReviewCount { get; set; }
			public bool IsBestSeller { get; set; }
			public bool IsDeleted { get; set; }
			public DateTime? CreatedAt { get; set; }
			public DateTime? UpdatedAt { get; set; }
			public List<string> ImageUrls { get; set; } = new List<string>(); // Mặc định là danh sách rỗng
		}

		public class CategoryDto
		{
			public long Id { get; set; }
			public string Name { get; set; }
			public long? ParentId { get; set; }
		}

		public class ManufacturerDto
		{
			public int Id { get; set; }
			public string Name { get; set; }
		}

		public class TagDto
		{
			public int Id { get; set; }
			public string Name { get; set; }
		}
	}
}