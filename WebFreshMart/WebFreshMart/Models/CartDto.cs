namespace WebFreshMart.Models
{
	public class CartDto
	{
		public long CartId { get; set; }
		public long? UserId { get; set; }
		public string SessionId { get; set; }
		public List<CartItemDto> Items { get; set; } = new List<CartItemDto>();
		public decimal TotalPrice { get; set; }
	}
}
