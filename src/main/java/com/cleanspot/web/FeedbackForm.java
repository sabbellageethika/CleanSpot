package com.cleanspot.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public class FeedbackForm {
	@Min(value = 1, message = "Choose a rating from 1 to 5.")
	@Max(value = 5, message = "Choose a rating from 1 to 5.")
	private int rating;

	@Size(max = 1000, message = "Feedback must be 1,000 characters or fewer.")
	private String comments;

	public int getRating() {
		return rating;
	}

	public void setRating(int rating) {
		this.rating = rating;
	}

	public String getComments() {
		return comments;
	}

	public void setComments(String comments) {
		this.comments = comments;
	}
}
