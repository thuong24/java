using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Text;
using System.Text.Json;
using System.Threading.Tasks;
using System.Collections.Generic;
using Microsoft.AspNetCore.Authorization;

namespace WebFreshMart.Pages.Admin
{
    [Authorize(Policy = "AdminOnly")]
    public class ProductTagsModel : PageModel
    {
        private readonly IHttpClientFactory _clientFactory;
        private readonly ILogger<ProductTagsModel> _logger; // Thêm ILogger

        public ProductTagsModel(IHttpClientFactory clientFactory, ILogger<ProductTagsModel> logger)
        {
            _clientFactory = clientFactory;
            _logger = logger;
        }

        public List<TagDto> Tags { get; set; } = new List<TagDto>();
        public List<ProductDto> Products { get; set; } = new List<ProductDto>();
        public List<ProductTagViewModel> ProductTags { get; set; } = new List<ProductTagViewModel>();
        [BindProperty]
        public ProductTagDto ProductTag { get; set; } = new ProductTagDto();
        public int CurrentPage { get; set; }
        public int TotalPages { get; set; }
        public int PageSize { get; set; } = 10;
        public string Sort { get; set; } = "productId,asc";

        public async Task OnGetAsync(int productPage = 0, int tagPage = 0, int? productId = null)
        {
            _logger.LogInformation("Loading tags and products for ProductTags page.");
            await LoadTagsAndProducts(productPage);
            await LoadProductTags(tagPage, productId);
        }

        public async Task<IActionResult> OnPostAddAsync()
        {
            if (!ModelState.IsValid)
            {
                _logger.LogWarning("ModelState is invalid: {Errors}", string.Join("; ", ModelState.Values.SelectMany(v => v.Errors).Select(e => e.ErrorMessage)));
                await LoadTagsAndProducts();
                await LoadProductTags();
                return Page();
            }

            _logger.LogInformation("Attempting to add product tag: ProductId={ProductId}, TagId={TagId}", ProductTag.ProductId, ProductTag.TagId);

            var client = _clientFactory.CreateClient();
            var token = Request.Cookies["AuthToken"];
            if (string.IsNullOrEmpty(token))
            {
                _logger.LogError("JWT token is missing.");
                TempData["Error"] = "Vui lòng đăng nhập với quyền ADMIN.";
                await LoadTagsAndProducts();
                await LoadProductTags();
                return Page();
            }

            client.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);
            var json = JsonSerializer.Serialize(ProductTag, new JsonSerializerOptions { PropertyNamingPolicy = JsonNamingPolicy.CamelCase });
            _logger.LogDebug("Sending POST request to API with body: {Json}", json);
            var content = new StringContent(json, Encoding.UTF8, "application/json");
            var response = await client.PostAsync("http://localhost:8080/api/v1/tags/product-tags", content);

            if (response.IsSuccessStatusCode)
            {
                _logger.LogInformation("Successfully added product tag.");
                TempData["Success"] = "Thêm tag cho sản phẩm thành công.";
                return RedirectToPage();
            }
            else
            {
                var errorContent = await response.Content.ReadAsStringAsync();
                _logger.LogError("Failed to add product tag. Status: {StatusCode}, Response: {ErrorContent}", response.StatusCode, errorContent);
                var error = JsonSerializer.Deserialize<ErrorResponse>(errorContent, new JsonSerializerOptions { PropertyNameCaseInsensitive = true });
                TempData["Error"] = error.Loi ?? $"Không thể thêm tag cho sản phẩm. Mã trạng thái: {response.StatusCode}";
                await LoadTagsAndProducts();
                await LoadProductTags();
                return Page();
            }
        }

        public async Task<IActionResult> OnPostDeleteAsync(int productId, int tagId)
        {
            _logger.LogInformation("Attempting to delete product tag: ProductId={ProductId}, TagId={TagId}", productId, tagId);

            var client = _clientFactory.CreateClient();
            var token = Request.Cookies["AuthToken"];
            if (string.IsNullOrEmpty(token))
            {
                _logger.LogError("JWT token is missing.");
                TempData["Error"] = "Vui lòng đăng nhập với quyền ADMIN.";
                return RedirectToPage();
            }

            client.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);
            var response = await client.DeleteAsync($"http://localhost:8080/api/v1/tags/product-tags/{productId}/{tagId}");

            if (response.IsSuccessStatusCode)
            {
                _logger.LogInformation("Successfully deleted product tag.");
                TempData["Success"] = "Xóa tag khỏi sản phẩm thành công.";
            }
            else
            {
                var errorContent = await response.Content.ReadAsStringAsync();
                _logger.LogError("Failed to delete product tag. Status: {StatusCode}, Response: {ErrorContent}", response.StatusCode, errorContent);
                var error = JsonSerializer.Deserialize<ErrorResponse>(errorContent, new JsonSerializerOptions { PropertyNameCaseInsensitive = true });
                TempData["Error"] = error.Loi ?? $"Không thể xóa tag khỏi sản phẩm. Mã trạng thái: {response.StatusCode}";
            }

            return RedirectToPage();
        }

        private async Task LoadTagsAndProducts(int pageIndex = 0)
        {
            var client = _clientFactory.CreateClient();
            client.BaseAddress = new Uri("http://localhost:8080/api/v1/");
            client.DefaultRequestHeaders.Add("Accept", "application/json");

            // Load tags
            _logger.LogDebug("Loading tags from API.");
            var tagResponse = await client.GetAsync("tags/n");
            if (tagResponse.IsSuccessStatusCode)
            {
                var json = await tagResponse.Content.ReadAsStringAsync();
                Tags = JsonSerializer.Deserialize<List<TagDto>>(json, new JsonSerializerOptions { PropertyNameCaseInsensitive = true });
                _logger.LogInformation("Successfully loaded {TagCount} tags.", Tags.Count);
            }
            else
            {
                _logger.LogError("Failed to load tags. Status: {StatusCode}", tagResponse.StatusCode);
                TempData["Error"] = "Không thể tải danh sách tag.";
            }

            // Load products with pagination
            _logger.LogDebug("Loading products from API with page: {Page}, size: {Size}, sort: {productId}", pageIndex, PageSize, Sort);
            var productResponse = await client.GetAsync($"products/n?page={pageIndex}&size={PageSize}&sort={Sort},asc");
            if (productResponse.IsSuccessStatusCode)
            {
                var json = await productResponse.Content.ReadAsStringAsync();
                var productPage = JsonSerializer.Deserialize<ProductPageDto>(json, new JsonSerializerOptions { PropertyNameCaseInsensitive = true });
                if (productPage != null && productPage.Products != null)
                {
                    Products = productPage.Products;
                    CurrentPage = productPage.CurrentPage;
                    TotalPages = productPage.TotalPages;
                    _logger.LogInformation("Successfully loaded {ProductCount} products for page {CurrentPage} of {TotalPages}.", Products.Count, CurrentPage, TotalPages);
                }
                else
                {
                    _logger.LogWarning("ProductPage or Products is null.");
                    Products = new List<ProductDto>();
                }
            }
            else
            {
                _logger.LogError("Failed to load products. Status: {StatusCode}", productResponse.StatusCode);
                TempData["Error"] = "Không thể tải danh sách sản phẩm.";
                Products = new List<ProductDto>();
            }
        }

        private async Task LoadProductTags(int pageIndex = 0, int? productId = null)
        {
            var client = _clientFactory.CreateClient();
            client.BaseAddress = new Uri("http://localhost:8080/api/v1/");
            client.DefaultRequestHeaders.Add("Accept", "application/json");
            ProductTags.Clear();
            var productsToLoad = productId.HasValue ? Products.Where(p => p.ProductId == productId).ToList() : Products;
            foreach (var product in productsToLoad)
            {
                if (product.ProductId.HasValue)
                {
                    _logger.LogDebug("Loading tags for product ID: {ProductId}", product.ProductId);
                    var response = await client.GetAsync($"tags/n/product/{product.ProductId}?page={pageIndex}&size={PageSize}&sort=id,asc");
                    if (response.IsSuccessStatusCode)
                    {
                        var json = await response.Content.ReadAsStringAsync();
                        var tagPage = JsonSerializer.Deserialize<TagPageDto>(json, new JsonSerializerOptions { PropertyNameCaseInsensitive = true });
                        if (tagPage != null && tagPage.Tags != null)
                        {
                            foreach (var tag in tagPage.Tags)
                            {
                                ProductTags.Add(new ProductTagViewModel
                                {
                                    ProductId = product.ProductId.Value,
                                    ProductName = product.Name,
                                    TagId = tag.Id,
                                    TagName = tag.Name,
                                    TagCurrentPage = tagPage.CurrentPage,
                                    TagTotalPages = tagPage.TotalPages,
                                    TagPageSize = tagPage.PageSize
                                });
                            }
                            _logger.LogInformation("Loaded {TagCount} tags for product ID: {ProductId}", tagPage.Tags.Count, product.ProductId);
                        }
                        else
                        {
                            _logger.LogWarning("TagPage or Tags is null for product ID: {ProductId}", product.ProductId);
                        }
                    }
                    else
                    {
                        _logger.LogWarning("No tags found for product ID: {ProductId}. Status: {StatusCode}", product.ProductId, response.StatusCode);
                    }
                }
                else
                {
                    _logger.LogWarning("Product has null ProductId: {ProductName}", product.Name);
                }
            }
        }
    }

    public class ProductTagDto
    {
        public int ProductId { get; set; }
        public int TagId { get; set; }
    }

    public class ProductTagViewModel
    {
        public int ProductId { get; set; }
        public string ProductName { get; set; }
        public int TagId { get; set; }
        public string TagName { get; set; }
        public int TagCurrentPage { get; set; }
        public int TagTotalPages { get; set; }
        public int TagPageSize { get; set; }
    }

    public class TagPageDto
    {
        public List<TagDto> Tags { get; set; }
        public int CurrentPage { get; set; }
        public long TotalItems { get; set; }
        public int TotalPages { get; set; }
        public int PageSize { get; set; }
    }
}