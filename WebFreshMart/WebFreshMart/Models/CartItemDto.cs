namespace WebFreshMart.Models
{
	public class CartItemDto
	{
		public long Id { get; set; }
		public long ProductId { get; set; }
		public string ProductName { get; set; }
		public decimal Price { get; set; }
		public int Quantity { get; set; }
		public string ImageUrl { get; set; }
	}
}
