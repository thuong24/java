using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using System;
using System.IdentityModel.Tokens.Jwt;
using static WebFreshMart.Pages.Admin.ManufacturersModel;
using System.Net.Http.Headers;
using System.Text.Json;
using WebFreshMart.Pages.Admin;
using static WebFreshMart.Pages.Admin.CategoriesModel;

namespace WebFreshMart.Pages
{
    public class IndexModel : PageModel
    {
        private readonly IHttpClientFactory _httpClientFactory;

        public IndexModel(IHttpClientFactory httpClientFactory)
        {
            _httpClientFactory = httpClientFactory;
        }

        public List<ProductDto> Products { get; set; } = new ();
		public List<ProductDto> ProductsNew { get; set; } = new();
		public List<CategoryDto> Categories { get; set; } = new();
        public Dictionary<long, List<CategoryDto>> CategoryTree { get; set; } = new();
        public List<ManufacturerDto> Manufacturers { get; set; } = new();
        public List<TagDto> Tags { get; set; } = new List<TagDto>();

        public async Task<IActionResult> OnGetAsync()
        {
            var client = _httpClientFactory.CreateClient();
            client.BaseAddress = new Uri("http://localhost:8080/api/v1/"); // Cập nhật BaseAddress
            client.DefaultRequestHeaders.Add("Accept", "application/json");
            try
            {

                var productResponse = await client.GetAsync($"products/n/bestsellers");
                productResponse.EnsureSuccessStatusCode();
                var productContent = await productResponse.Content.ReadAsStringAsync();
                Products = JsonSerializer.Deserialize<List<ProductDto>>(
                    productContent,
                    new JsonSerializerOptions { PropertyNameCaseInsensitive = true }
                ) ?? new List<ProductDto>();

				var productnewResponse = await client.GetAsync($"products/n/new");
				productResponse.EnsureSuccessStatusCode();
				var productnewContent = await productResponse.Content.ReadAsStringAsync();
				ProductsNew = JsonSerializer.Deserialize<List<ProductDto>>(
					productContent,
					new JsonSerializerOptions { PropertyNameCaseInsensitive = true }
				) ?? new List<ProductDto>();

				// Lấy danh sách danh mục
				var categoryResponse = await client.GetAsync("categories/n");
                categoryResponse.EnsureSuccessStatusCode();
                var categoryContent = await categoryResponse.Content.ReadAsStringAsync();
                Categories = JsonSerializer.Deserialize<List<CategoryDto>>(
                    categoryContent,
                    new JsonSerializerOptions { PropertyNameCaseInsensitive = true }
                ) ?? new List<CategoryDto>();
               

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
    }
}