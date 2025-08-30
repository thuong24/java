using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using Microsoft.Extensions.Logging;
using System;
using System.Collections.Generic;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Text.Json;
using System.Threading.Tasks;
using WebFreshMart.Pages.Admin;
using static WebFreshMart.Pages.Admin.ManufacturersModel;

namespace WebFreshMart.Pages
{
	public class ProductModel : PageModel
	{
		private readonly IHttpClientFactory _httpClientFactory;

		public ProductModel(IHttpClientFactory httpClientFactory)
		{
			_httpClientFactory = httpClientFactory;
		}

		public ProductPageDto ProductPage { get; set; } = new ProductPageDto { Products = new List<ProductDto>() };
		public int CurrentPage { get; set; }
		public int TotalPages { get; set; }
		public int PageSize { get; set; } = 10;
		public string Sort { get; set; } = "productId,asc";
		public List<CategoryDto> Categories { get; set; } = new();
		public Dictionary<long, List<CategoryDto>> CategoryTree { get; set; } = new();
		public List<ManufacturerDto> Manufacturers { get; set; } = new();
		public List<TagDto> Tags { get; set; } = new List<TagDto>();

		public async Task<IActionResult> OnGetAsync(int page = 0, int size = 10, string sort = "productId,asc")
		{

			var client = _httpClientFactory.CreateClient();
			client.BaseAddress = new Uri("http://localhost:8080/api/v1/"); // Cập nhật BaseAddress
			client.DefaultRequestHeaders.Add("Accept", "application/json");

			try
			{
				// Lấy danh sách sản phẩm
				var query = $"?page={page}&size={size}&sort={sort}";
				var productResponse = await client.GetAsync($"products/n{query}");
				productResponse.EnsureSuccessStatusCode();
				var productContent = await productResponse.Content.ReadAsStringAsync();
				ProductPage = JsonSerializer.Deserialize<ProductPageDto>(
					productContent,
					new JsonSerializerOptions { PropertyNameCaseInsensitive = true }
				) ?? new ProductPageDto { Products = new List<ProductDto>() };

				CurrentPage = ProductPage.CurrentPage;
				TotalPages = ProductPage.TotalPages;
				PageSize = ProductPage.PageSize;
				Sort = sort;

				// Lấy danh sách danh mục
				var categoryResponse = await client.GetAsync("categories/n");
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
					// Nếu ParentId = null -> coi như root (dùng key = 0)
					var key = category.ParentId ?? 0;

					if (!CategoryTree.ContainsKey(key))
					{
						CategoryTree[key] = new List<CategoryDto>();
					}

					CategoryTree[key].Add(category);

				}

				// Lấy danh sách nhà sản xuất
				var manufacturerResponse = await client.GetAsync("manufacturers/n");
				manufacturerResponse.EnsureSuccessStatusCode();
				var manufacturerContent = await manufacturerResponse.Content.ReadAsStringAsync();
				Manufacturers = JsonSerializer.Deserialize<List<ManufacturerDto>>(manufacturerContent, new JsonSerializerOptions { PropertyNameCaseInsensitive = true }) ?? new List<ManufacturerDto>();

				// Lấy danh sách tag
				var tagResponse = await client.GetAsync("tags/n");
				tagResponse.EnsureSuccessStatusCode();
				var tagContent = await tagResponse.Content.ReadAsStringAsync();
				Tags = JsonSerializer.Deserialize<List<TagDto>>(tagContent, new JsonSerializerOptions { PropertyNameCaseInsensitive = true }) ?? new List<TagDto>();

			}
			catch (HttpRequestException ex)
			{
				ModelState.AddModelError(string.Empty, $"Lỗi khi lấy dữ liệu: {ex.Message}");
				return Page();
			}
			catch (JsonException ex)
			{
				ModelState.AddModelError(string.Empty, $"Lỗi khi xử lý dữ liệu: {ex.Message}");
				return Page();
			}
			catch (Exception ex)
			{
				ModelState.AddModelError(string.Empty, $"Lỗi không xác định: {ex.Message}");
				return Page();
			}

			return Page();
		}

		public class ProductPageDto
		{
			public List<ProductDto> Products { get; set; }
			public int CurrentPage { get; set; }
			public int TotalPages { get; set; }
			public int PageSize { get; set; }
			public int TotalItems { get; set; }
		}

		public class ProductDto
		{
			public long ProductId { get; set; }
			public string Name { get; set; }
			public string Description { get; set; }
			public decimal Price { get; set; }
			public decimal SalePrice { get; set; }
			public string ImageUrl { get; set; } // Thêm trường này để tương thích
			public long CategoryId { get; set; }
			public double? Rating { get; set; }
			public int? ReviewCount { get; set; }
			public List<string> ImageUrls { get; set; } // Thêm để khớp với API response
		}

		public class CategoryDto
		{
			public long Id { get; set; }
			public string Name { get; set; }
			public long? ParentId { get; set; }
		}
	}
}