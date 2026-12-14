package com.busbook.model;

import java.util.*;

/** Extra pick-up / drop points inside each city. Add or rename points here; "|" separates them. */
public final class CityPoints {
    private CityPoints() {}

    private static final Map<String, String> EXTRA = Map.ofEntries(
            Map.entry("Mumbai", "Borivali National Park Gate|Andheri East Highway|Sion Circle|Vashi Plaza"),
            Map.entry("Pune", "Shivajinagar|Wakad Bridge|Hadapsar Gadital"),
            Map.entry("Lonavala", "Lonavala Railway Station|Khandala Exit"),
            Map.entry("Kolhapur", "Tawade Hotel Junction|Dabholkar Corner"),
            Map.entry("Belagavi", "RPD Cross|Channamma Circle"),
            Map.entry("Goa", "Mapusa Bus Stand|Margao Kadamba Stand"),
            Map.entry("Hubballi", "Old Bus Stand|Unkal Cross"),
            Map.entry("Davanagere", "PB Road Bypass|Vidyanagar"),
            Map.entry("Bengaluru", "Tin Factory|Silk Board Junction|Electronic City|Hebbal|Yeshwanthpur|Marathahalli"),
            Map.entry("Mysuru", "Vijayanagar|Columbia Asia Junction"),
            Map.entry("Mandya", "Sanjay Circle|Highway Bypass"),
            Map.entry("Ramanagara", "Ramanagara Bus Stand|Ijoor Circle"),
            Map.entry("Hassan", "Dairy Circle|Hassan Bypass"),
            Map.entry("Mangaluru", "Lalbagh|Pumpwell Circle"),
            Map.entry("Vellore", "Green Circle|Katpadi Junction"),
            Map.entry("Chennai", "Guindy|Tambaram|Perungalathur|Poonamallee"),
            Map.entry("Salem", "Old Bus Stand|Five Roads Junction"),
            Map.entry("Coimbatore", "Ukkadam|Singanallur"),
            Map.entry("Kochi", "Edappally|Aluva|Kaloor"),
            Map.entry("Anantapur", "Clock Tower|NH44 Bypass"),
            Map.entry("Kurnool", "Raj Vihar Circle|Bellary Chowrasta"),
            Map.entry("Hyderabad", "Ameerpet|KPHB Colony|LB Nagar|Gachibowli"),
            Map.entry("Delhi", "Anand Vihar ISBT|Sarai Kale Khan|Dhaula Kuan"),
            Map.entry("Chandigarh", "ISBT Sector 43|Tribune Chowk"),
            Map.entry("Amritsar", "Golden Gate|Amritsar Railway Station"),
            Map.entry("Jammu", "Narwal Bypass|Jammu Tawi Station"),
            Map.entry("Srinagar", "Lal Chowk|Pantha Chowk"),
            Map.entry("Jaipur", "Narayan Singh Circle|200 Feet Bypass"),
            Map.entry("Ajmer", "Ajmer Railway Station|Adarsh Nagar"),
            Map.entry("Udaipur", "Udaipole|Pratap Nagar"),
            Map.entry("Jodhpur", "Paota Circle|Jodhpur Railway Station"),
            Map.entry("Agra", "ISBT Agra|Bhagwan Talkies"),
            Map.entry("Gwalior", "Gwalior Railway Station|Gole ka Mandir"),
            Map.entry("Jhansi", "Jhansi Railway Station|Elite Crossing"),
            Map.entry("Lucknow", "Charbagh|Polytechnic Chauraha"),
            Map.entry("Kanpur", "Rawatpur|Ramadevi Chauraha"),
            Map.entry("Varanasi", "Varanasi Junction|Lanka Gate"),
            Map.entry("Patna", "Gandhi Maidan|Patna Junction"),
            Map.entry("Haridwar", "Rishikul Chowk|Shantikunj"),
            Map.entry("Dehradun", "Clock Tower|Rispana Bridge"),
            Map.entry("Shimla", "Old Bus Stand|Tutikandi Bypass"),
            Map.entry("Ahmedabad", "Paldi|Iskcon Cross Roads|CTM Cross Road"),
            Map.entry("Surat", "Kamrej Char Rasta|Udhna Darwaja"),
            Map.entry("Vadodara", "Amit Nagar Circle|Golden Chokdi"),
            Map.entry("Indore", "Vijay Nagar|Teen Imli Square"),
            Map.entry("Bhopal", "Lalghati|Habibganj Naka"),
            Map.entry("Nagpur", "Sitabuldi|Chhatrapati Square"),
            Map.entry("Solapur", "Old Pune Naka|Solapur Railway Station"),
            Map.entry("Nashik", "Dwarka Circle|CBS Nashik"),
            Map.entry("Aurangabad", "CIDCO Bus Stand|Baba Petrol Pump"),
            Map.entry("Raipur", "Pachpedi Naka|Tatibandh"),
            Map.entry("Bhubaneswar", "Jayadev Vihar|Rasulgarh Square"),
            Map.entry("Kolkata", "Howrah Station|Science City|Karunamoyee"),
            Map.entry("Visakhapatnam", "Maddilapalem|Gajuwaka"),
            Map.entry("Vijayawada", "Benz Circle|Varadhi Junction"),
            Map.entry("Tirupati", "Leela Mahal Circle|Tirupati Railway Station"),
            Map.entry("Asansol", "City Bus Terminus|Kalipahari Bypass"),
            Map.entry("Ranchi", "Kantatoli|Ratu Road"),
            Map.entry("Siliguri", "Siliguri Junction|Sevoke More"),
            Map.entry("Guwahati", "Paltan Bazaar|Khanapara"),
            Map.entry("Tiruchirappalli", "Central Bus Stand|Srirangam"),
            Map.entry("Madurai", "Periyar Bus Stand|Arapalayam"),
            Map.entry("Kanyakumari", "Kanyakumari Railway Station|Vivekananda Puram"),
            Map.entry("Thiruvananthapuram", "Kazhakuttom|Technopark Gate"),
            Map.entry("Kozhikode", "Palayam|Thondayad Junction"));

    /** All points for a stop: its main point first, then the extra ones. */
    public static List<String> of(Stop stop) {
        List<String> points = new ArrayList<>();
        points.add(stop.getPoint());
        String extra = EXTRA.get(stop.getCity());
        if (extra != null) points.addAll(List.of(extra.split("\\|")));
        return points;
    }
}
